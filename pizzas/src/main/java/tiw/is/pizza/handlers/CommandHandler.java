package tiw.is.pizza.handlers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.DeliverCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import tiw.is.annotations.Component;
import tiw.is.context.Context;
import tiw.is.messaging.AmqpClient;
import tiw.is.pizza.dto.CommandDto;
import tiw.is.pizza.dto.OrderedPizzaDto;
import tiw.is.pizza.dto.PizzaDto;
import tiw.is.pizza.entities.Command;
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.repositories.CommandRepository;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static tiw.is.pizza.dto.CommandDto.DELIVERY_TIME_FORMATTER;

@Component
public class CommandHandler {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());
    protected final Marker processingMarker = MarkerFactory.getMarker("COMMAND_PROCESSING");
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, AmqpClient> amqpClients = new HashMap<>();

    protected CommandRepository commandRepository;

    private AmqpClient sharedExchangeClient;
    private static final String NOTIFY_EXCHANGE = "commands_exchange";

    private static final String TOPIC_EXCHANGE = "pizzas_topic";
    public static final String CLAIM_KEY = "pizza.claim";
    private static final String READY_KEY = "pizza.ready";

    private final Map<Integer, OrderedPizzaDto> waitingPizzas = new HashMap<>();
    private final Object claimLock = new Object();

    private static final String ANNOUNCE_EXCHANGE = "pizzas_announce";
    private static final String WORK_QUEUE_NAME = "pizzaioli_workers";
    private static final String HANDLER_READY_QUEUE = "handler_ready";

    // channel partagé monochannel
    private Channel sharedChannel;

    public CommandHandler() {}

    public CommandHandler(Context context) {
        this.commandRepository = (CommandRepository) context.lookup("/application/beans/CommandRepository");
    }

    public void onStart() {
        initAmqpClients();
    }

    private void initAmqpClients() {
        logger.info(" [*] CommandHandler initializing AMQP clients...");
        if (!amqpClients.isEmpty()) return;

        try {
            AmqpClient sharedTopicClient = AmqpClient.startSharedTopicExchangeClient(TOPIC_EXCHANGE);
            amqpClients.put("work", sharedTopicClient);

            AmqpClient announceClient = AmqpClient.startSharedFanoutExchangeClient(ANNOUNCE_EXCHANGE);
            amqpClients.put("announce", announceClient);

            sharedChannel = sharedTopicClient.getChannel();
            sharedChannel.exchangeDeclare(TOPIC_EXCHANGE, BuiltinExchangeType.TOPIC, false);
            sharedChannel.queueDeclare(WORK_QUEUE_NAME, false, false, false, null);
            sharedChannel.queueDeclare("claim_queue", false, false, false, null);
            sharedChannel.queueBind("claim_queue", TOPIC_EXCHANGE, CLAIM_KEY);
            sharedChannel.basicConsume("claim_queue", true, claimCallback(), tag -> {});

            // Queue handler pour recevoir pizzas prêtes
            sharedChannel.queueDeclare(HANDLER_READY_QUEUE, false, false, false, null);
            sharedChannel.queueBind(HANDLER_READY_QUEUE, TOPIC_EXCHANGE, READY_KEY);

            sharedChannel.basicConsume(HANDLER_READY_QUEUE, true, pizzaPreparedCallback(), consumerTag -> {});
            logger.info(processingMarker, "Handler listening on queue '{}' for key '{}'", HANDLER_READY_QUEUE, READY_KEY);

            // Exchange pour notifier le client final
            sharedExchangeClient = AmqpClient.startSharedExchangeClient(NOTIFY_EXCHANGE);

        } catch (Exception e) {
            throw new RuntimeException("Failed to init AMQP clients", e);
        }
    }

    public void dispatchCommand(Command command) {
        String deliveryTime = command.getDeliveryTime().format(DELIVERY_TIME_FORMATTER);
        AmqpClient announceClient = amqpClients.get("announce");
        try {
            for (Pizza pizza : command.getPizzas()) {
                OrderedPizzaDto orderedPizzaDto = new OrderedPizzaDto(PizzaDto.fromEntity(pizza), command.getId(), deliveryTime);
                byte[] body = mapper.writeValueAsBytes(orderedPizzaDto);
                Thread.sleep(100);
                announceClient.sendObjectToExchange(ANNOUNCE_EXCHANGE, "", orderedPizzaDto);
                waitingPizzas.put(orderedPizzaDto.pizzaDto().id(), orderedPizzaDto);
                logger.debug(processingMarker, "Published pizza {} of command {} to topic exchange.", pizza.getId(), command.getId());
            }
        } catch (Exception e) {
            logger.error("Failed to dispatch command on shared channel", e);
        }
    }

    private DeliverCallback claimCallback() {
        return (consumerTag, delivery) -> {
            try {
                String pizzaioloName = new String(delivery.getBody(), StandardCharsets.UTF_8);

                // SYNCHRONISER l'accès à waitingPizzas
                synchronized (claimLock) {
                    logger.info(processingMarker, "[CLAIM] Received claim from {}", pizzaioloName);

                    if (waitingPizzas.isEmpty()) {
                        logger.warn(processingMarker, "[NO PIZZA] No pizza to assign for {}", pizzaioloName);
                        return;
                    }

                    OrderedPizzaDto next = waitingPizzas.values().iterator().next();
                    waitingPizzas.remove(next.pizzaDto().id());
                    String cleanName = pizzaioloName.replace("\"", "");
                    String assignRoutingKey = "assign." + cleanName;

                    logger.info(processingMarker, "[ASSIGN] Assigning pizza {} to {}",
                            next.pizzaDto().id(), cleanName);

                    amqpClients.get("work").sendObjectToExchange(
                            TOPIC_EXCHANGE,
                            assignRoutingKey,
                            next
                    );
                } // Fin du synchronized
            } catch (Exception e) {
                logger.error(processingMarker, "Error in claimCallback", e);
            }
        };
    }

    public void close() {
        amqpClients.values().forEach(AmqpClient::stopAmqpClient);
        AmqpClient.stopSharedExchangeClient();
        logger.info(" [x] CommandHandler stopped all AMQP connections.");
    }

    private DeliverCallback pizzaPreparedCallback() {
        return (consumerTag, delivery) -> {
            try {
                String message = new String(delivery.getBody(), StandardCharsets.UTF_8);
                logger.info(" [x] CommandHandler received message on channel {}: '{}'", delivery.getEnvelope().getRoutingKey(), message);

                OrderedPizzaDto orderedPizzaDto = mapper.readValue(message, OrderedPizzaDto.class);
                if (orderedPizzaDto.pizzaDto().ready()) {
                    Command command = commandRepository.findById(orderedPizzaDto.commandId());
                    if (command != null && command.isReady()) {
                        String routingKey = command.getCustomer().getName() + "_" + command.getId();
                        sharedExchangeClient.sendObjectToExchange(NOTIFY_EXCHANGE, routingKey, CommandDto.fromEntity(command));
                        logger.warn(processingMarker, "Command {} is ready; notifying customer {}.", command.getId(), command.getCustomer().getName());
                    }
                }
            } catch (Exception e) {
                logger.error("Exception while handling pizzaPreparedCallback", e);
            }
        };
    }
}
