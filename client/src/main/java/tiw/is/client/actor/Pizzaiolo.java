package tiw.is.client.actor;


import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.DeliverCallback;
import org.jetbrains.annotations.NotNull;
import tiw.is.client.task.AtomicFunction;
import tiw.is.messaging.AmqpClient;
import tiw.is.pizza.dto.OrderedPizzaDto;
import tiw.is.pizza.dto.PizzaDto;
import tiw.is.server.implementation.Server;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.io.IOException;

import static tiw.is.messaging.AmqpClient.AMQP_MARKER;

public class Pizzaiolo extends AActor implements IActor {
    private List<String> unFinishedCommands;
    private String currentPizza;
    private String currentCommand;
    private AmqpClient sharedTopicClient;
    private final ObjectMapper mapper = new ObjectMapper();
    private boolean cont = true; // Variable de contrôle pour l'exécution continue du scénario
    private boolean occupied = false; // Indique si le pizzaiolo est occupé à préparer une pizza
    private int preparedPizzasCount = 0; // Compteur de pizzas préparées (pour optimisations futures)


    // topic exchange et routing key (doivent correspondre au handler)
    private static final String TOPIC_EXCHANGE = "pizzas_topic";
    private static final String READY_KEY = "pizza.ready";
    private static final String CLAIM_KEY = "pizza.claim";
    private static final String ANNOUNCE_EXCHANGE = "pizzas_announce";
    private static final String SHARED_QUEUE = "pizzaioli_workers";
    private Channel consumeChannel;


    public Pizzaiolo(Server server, String consumingChannelName, String producingChannelName, String name) {
        super(server, name);
    }

    protected void initAtoms() {
        atoms.put("listUnfinishedCommands", () -> {
            @SuppressWarnings("unchecked")
            List<String> commands = (List<String>) server.processRequest("admin", "listUnfinishedCommands", params);
            unFinishedCommands = commands;
            logger.info("Pizzaiolo {} requested unfinished commands:", name);
            commands.forEach(logger::info);
        });
        atoms.put("markPizzaAsCooked", () -> {
            params.put("transactional", true);
            params.put("pizza", currentPizza);
            server.processRequest("pizzaiolo", "markPizzaAsCooked", params);
            logger.warn("Pizzaiolo {} marked pizza {} et cooked.", name, currentPizza);
            params.clear();
        });
        atoms.put("markCommandAsReady", () -> {
            params.put("transactional", true);
            params.put("command", currentCommand);
            server.processRequest("pizzaiolo", "markCommandAsReady", params);
            logger.info("Pizzaiolo {} marked command {} as ready.", name, currentCommand);
            params.clear();
        });
        atoms.put("stopWorkScenario", () -> {
            this.cont = false;
            logger.warn(processingMarker, "Pizzaiolo {} says: Yippee! Finished working... \uD83D\uDE00 for today.", name);
            // Ne pas arrêter le client shared d'envoi ici (géré globalement)
        });
    }

    public void setCurrentPizza(String currentPizza) {
        this.currentPizza = currentPizza;
    }

    public void setCurrentCommand(String currentCommand) {
        this.currentCommand = currentCommand;
    }

    public List<String> getUnFinishedCommands() {
        return unFinishedCommands;
    }

    public int getPreparedPizzasCount() {
        return preparedPizzasCount;
    }

    /// ////////////////////////////////////// ///
    /// Scénarios supplémentaires (dynamiques) ///
    /// ////////////////////////////////////// ///

    /**
     * Démarre le scénario dans lequel un pizzaiolo prépare des pizzas.
     * @param preparationSpeed Vitesse de préparation d'une pizza en millisecondes
     * @param waitTime Temps d'attente entre chaque vérification de tâches en millisecondes
     * @param waitMessage Message à afficher pendant l'attente
     * @throws InterruptedException En cas d'interruption du thread
     */
    public void startWorkScenario(int preparationSpeed, int waitTime, String waitMessage) {

        sharedTopicClient = AmqpClient.startSharedTopicExchangeClient(TOPIC_EXCHANGE);
        AmqpClient pizzaAnnounceClient = AmqpClient.startSharedFanoutExchangeClient(ANNOUNCE_EXCHANGE);
        try {
            // Subscribe to fanout announcements so the pizzaiolo sees every new pizza announcement
            pizzaAnnounceClient.receive((consumerTag, delivery) -> {
                try {
                    logger.warn(processingMarker, "[ANNOUNCE] Pizzaiolo {} received announcement", name);
                    if (!occupied) {
                        Thread.sleep(200);
                        logger.warn(processingMarker, "[ANNOUNCE] Pizzaiolo {} tried to claim", name);
                        sharedTopicClient.sendObjectToExchange(TOPIC_EXCHANGE, CLAIM_KEY, name);
                    }
                } catch (Exception e) {
                    logger.error("Error handling announce message", e);
                }
            });
            String assignRoutingKey = "assign." + name;

        // Créer une queue dédiée à CE pizzaiolo
            consumeChannel = sharedTopicClient.getChannel();

            // déclarer l'exchange topic si pas encore existant
            consumeChannel.exchangeDeclare(TOPIC_EXCHANGE, BuiltinExchangeType.TOPIC, false);

            // Queue dédiée au pizzaiolo
            consumeChannel.queueDeclare(name + "_queue", false, false, false, null);
            consumeChannel.queueBind(
                    name + "_queue",
                    TOPIC_EXCHANGE,
                    assignRoutingKey
            );

            consumeChannel.basicConsume(
                    name + "_queue",
                    true,
                    generatePreparationCallback(preparationSpeed),
                    consumerTag -> {}
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        this.atoms.put("waitForTasks", waitForTasks(waitTime, waitMessage));
        this.runScenario("waitForTasks", false);
    }


    private AtomicFunction waitForTasks(int interval, String message) {
        return () -> {
            logger.warn(processingMarker, "Pizzaiolo {} says: Starting work scenario...", name);
            logger.info("Pizzaiolo {} starts waiting for tasks.", name);
            while (cont) {
                try {
                    if(message != null) {
                        logger.debug("Pizzaiolo {} says: {}", name, message);
                    }
                    Thread.sleep(interval);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            }
        };
    }

    private DeliverCallback generatePreparationCallback(int speed) {
        return (consumerTag, delivery) -> {
            try {
                occupied = true;
                String json = new String(delivery.getBody(), StandardCharsets.UTF_8);

                logger.warn(AMQP_MARKER,
                        "Pizzaiolo {} received on key {} : {}",
                        name,
                        delivery.getEnvelope().getRoutingKey(),
                        json
                );
                logger.warn(processingMarker, "[ANNOUNCE] Pizzaiolo {} got it", name);
                OrderedPizzaDto received = mapper.readValue(json, OrderedPizzaDto.class);
                PizzaDto pizzaDto = received.pizzaDto();
                // si pas encore prête -> simule la préparation
                if (!pizzaDto.ready()) {
                    Thread.sleep(speed);

                    currentPizza = PizzaDto.serialize(pizzaDto);
                    this.atoms.get("markPizzaAsCooked").apply();

                    OrderedPizzaDto readyDto = getOrderedPizzaDto(pizzaDto, received);

                    logger.warn(
                            "Pizzaiolo {} publishing READY on {} with key {}",
                            name, TOPIC_EXCHANGE, READY_KEY
                    );

                    sharedTopicClient.sendObjectToExchange(
                            TOPIC_EXCHANGE, READY_KEY, readyDto
                    );
                    preparedPizzasCount++;
                }
                occupied = false;
            } catch (Exception e) {
                logger.error("Exception in Pizzaiolo preparation callback", e);
                occupied = false;
            }
        };
    }

    private static @NotNull OrderedPizzaDto getOrderedPizzaDto(PizzaDto pizzaDto, OrderedPizzaDto received) {
        return new OrderedPizzaDto(
                new PizzaDto(
                        pizzaDto.id(),
                        pizzaDto.name(),
                        pizzaDto.base(),
                        pizzaDto.ingredients(),
                        pizzaDto.price(),
                        true
                ),
                received.commandId(),
                received.deliveryTime()
        );
    }

}
