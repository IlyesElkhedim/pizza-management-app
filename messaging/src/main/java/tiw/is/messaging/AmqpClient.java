package tiw.is.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

import java.io.IOException;
import java.net.URISyntaxException;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.TimeoutException;

/**
 * Client RabbitMQ basique pour une queue AMQP.
 * TODO à améliorer au long du TP...
 */
public final class AmqpClient {
    public static final Marker AMQP_MARKER = MarkerFactory.getMarker("AMQP_CLIENT");
    private static final Logger LOGGER = LoggerFactory.getLogger(AmqpClient.class);
    private static final String CONN_URI = "amqp://guest:guest@localhost:5672/pizzas";
    private static final ConnectionFactory FACTORY = new ConnectionFactory();
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private final Connection connection;
    private final Channel channel;
    private final String queueName;

    // Shared exchange resources (one per JVM/ process)
    private static Connection sharedConnection = null;
    private static Channel sharedChannel = null;
    private static String sharedExchange = null;

    /**
     * Création d'un client en fonction des paramètres "en dur" de l'application et pour un nom de queue donné.
     * Doit être appelé par la méthode statique <code>startClient</code>
     * @param queueName nom de la queue à laquelle le client pourra s'abonner et sur laquelle il pourra publier
     * @throws URISyntaxException catchée par la méthode startClient
     * @throws NoSuchAlgorithmException catchée par la méthode startClient
     * @throws KeyManagementException catchée par la méthode startClient
     * @throws IOException catchée par la méthode startClient
     * @throws TimeoutException catchée par la méthode startClient
     */
    private AmqpClient(String queueName) throws URISyntaxException, NoSuchAlgorithmException, KeyManagementException, IOException, TimeoutException {
        FACTORY.setUri(CONN_URI);
        connection = FACTORY.newConnection();
        channel = connection.createChannel();
        LOGGER.info(AMQP_MARKER, " [x] AMQP client connected");
        this.queueName = queueName;
        channel.queueDeclare(queueName, false, false, false, null);
        LOGGER.info(AMQP_MARKER, " [x] Queue declared");
    }

    // Private ctor for shared exchange clients: wraps the shared channel/connection
    private AmqpClient(Connection connection, Channel channel, String queueName) {
        this.connection = connection;
        this.channel = channel;
        this.queueName = queueName;
    }

    /**
     * Destructeur : à utiliser autant que faire se peut...
     * @throws IOException catchée par la méthode stopClient
     * @throws TimeoutException catchée par la méthode stopClient
     */
    private void destroy() throws IOException, TimeoutException {
        channel.close();
        connection.close();
    }

    /**
     * Envoi d'un message sur la queue.
     * @param message le message à envoyer
     */
    public void sendText(String message) {
        try {
            channel.basicPublish("", queueName, null, message.getBytes());
            LOGGER.info(AMQP_MARKER, " [x] Sent '{}' as text on {}.", message, queueName);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Envoi d'un objet sérialisé en JSON sur la queue.
     * @param object le message à envoyer
     */
    public void sendObject(Object object) {
        try {
            byte[] json = OBJECT_MAPPER.writeValueAsString(object).getBytes();
            channel.basicPublish("", queueName, null, json);
            LOGGER.info(AMQP_MARKER, " [x] Sent '{}' as object on {}.", object.toString(), queueName);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Déclenchement d'un callback à la réception d'un message.
     * @param deliverCallback le callback à déclencher
     */
    public void receive(DeliverCallback deliverCallback) {
        try {
            channel.basicConsume(queueName, true, deliverCallback, consumerTag -> { });
            LOGGER.info(AMQP_MARKER, " [x] Message callback subscribed.");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Helper de création d'un client.
     * @param queueName nom de la queue à laquelle le client sera connecté
     * @return un client sur le vhost de l'application et connecté à la queue passée en paramètre
     */
    public static AmqpClient startAmqpClient(String queueName) {
        try {
            LOGGER.info(AMQP_MARKER, "Starting AMQP client for queue '{}'", queueName);
            return new AmqpClient(queueName);
        } catch (IOException | TimeoutException | KeyManagementException | NoSuchAlgorithmException |
                 URISyntaxException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Helper de destruction d'un client.
     * @param amqpClient le client en détruire
     */
    public static void stopAmqpClient(AmqpClient amqpClient) {
        try {
            LOGGER.info(AMQP_MARKER, "Stopping AMQP client for queue '{}'", amqpClient.queueName);
            amqpClient.destroy();
        } catch (IOException | TimeoutException e) {
            throw new RuntimeException(e);
        }
    }

    public Channel getChannel() {
        return channel;
    }

    // --------------------------
    // Exchange shared helpers
    // --------------------------

    /**
     * Démarre (ou récupère) une connection/channel partagé pour un exchange donné.
     * Le channel partagé est unique par JVM et sera réutilisé par tous les composants souhaitant publier/consommer
     * via cet exchange. L'exchange est déclaré en type "direct" (routage par clé).
     * @param exchangeName nom de l'exchange
     * @return un AmqpClient qui wrap le channel partagé (queueName = null)
     */
    public static synchronized AmqpClient startSharedExchangeClient(String exchangeName) {
        try {
            if (sharedConnection == null || sharedChannel == null) {
                FACTORY.setUri(CONN_URI);
                sharedConnection = FACTORY.newConnection();
                sharedChannel = sharedConnection.createChannel();
                // déclarer un exchange direct pour les notifications
                sharedChannel.exchangeDeclare(exchangeName, BuiltinExchangeType.DIRECT, false, false, null);
                sharedExchange = exchangeName;
                LOGGER.info(AMQP_MARKER, " [x] Shared exchange '{}' declared and shared channel ready", exchangeName);
            } else if (!exchangeName.equals(sharedExchange)) {
                // si on veut un autre exchange, le déclarer sur le même channel
                sharedChannel.exchangeDeclare(exchangeName, BuiltinExchangeType.DIRECT, false, false, null);
                sharedExchange = exchangeName;
                LOGGER.info(AMQP_MARKER, " [x] Another exchange '{}' declared on shared channel", exchangeName);
            }
            return new AmqpClient(sharedConnection, sharedChannel, null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Helper de démarrage d'un exchange partagé de type topic.
     * Semblable à startSharedExchangeClient mais pour BuiltinExchangeType.TOPIC.
     * @param exchangeName nom de l'exchange
     * @return AmqpClient wrapant le channel partagé
     */
    public static synchronized AmqpClient startSharedTopicExchangeClient(String exchangeName) {
        try {
            if (sharedConnection == null || sharedChannel == null) {
                FACTORY.setUri(CONN_URI);
                sharedConnection = FACTORY.newConnection();
                sharedChannel = sharedConnection.createChannel();

                sharedChannel.exchangeDeclare(exchangeName, BuiltinExchangeType.TOPIC, false, false, null);
                sharedExchange = exchangeName;
            } else if (!exchangeName.equals(sharedExchange)) {
                sharedChannel.exchangeDeclare(exchangeName, BuiltinExchangeType.TOPIC, false, false, null);
                sharedExchange = exchangeName;
            }

            // ← Ajout ici : créer une queue auto-nommée
            String queue = sharedChannel.queueDeclare().getQueue();

            LOGGER.info(AMQP_MARKER, " [x] Created anonymous queue '{}'", queue);

            return new AmqpClient(sharedConnection, sharedChannel, queue);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Helper de démarrage d'un exchange partagé de type fanout.
     * Déclare l'exchange en FANOUT, crée une queue anonyme et la bind à l'exchange
     * pour que tous les consommateurs reçoivent la même annonce.
     * @param exchangeName nom de l'exchange
     * @return AmqpClient wrapant le channel partagé et la queue anonyme bindée
     */
    public static synchronized AmqpClient startSharedFanoutExchangeClient(String exchangeName) {
        try {
            if (sharedConnection == null || sharedChannel == null) {
                FACTORY.setUri(CONN_URI);
                sharedConnection = FACTORY.newConnection();
                sharedChannel = sharedConnection.createChannel();

                sharedChannel.exchangeDeclare(exchangeName, BuiltinExchangeType.FANOUT, false, false, null);
                sharedExchange = exchangeName;
            } else if (!exchangeName.equals(sharedExchange)) {
                sharedChannel.exchangeDeclare(exchangeName, BuiltinExchangeType.FANOUT, false, false, null);
                sharedExchange = exchangeName;
            }

            // créer une queue anonyme et la binder à l'exchange (fanout n'utilise pas de routing key)
            String queue = sharedChannel.queueDeclare().getQueue();
            sharedChannel.queueBind(queue, exchangeName, "");
            LOGGER.info(AMQP_MARKER, " [x] Created anonymous queue '{}' and bound it to fanout exchange '{}'", queue, exchangeName);

            return new AmqpClient(sharedConnection, sharedChannel, queue);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Arrête la connection/channel partagé si elle existe.
     */
    public static synchronized void stopSharedExchangeClient() {
        try {
            if (sharedChannel != null) {
                LOGGER.info(AMQP_MARKER, "Stopping shared AMQP resources for exchange '{}'", sharedExchange);
                sharedChannel.close();
                sharedConnection.close();
                sharedChannel = null;
                sharedConnection = null;
                sharedExchange = null;
            }
        } catch (IOException | TimeoutException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Envoie un message sur l'exchange partagé avec la routing key spécifiée.
     * @param exchange l'exchange (doit être le même que celui initialisé)
     * @param routingKey la clé de routage (par ex. customerName_commandId)
     * @param message le message texte
     */
    public void sendTextToExchange(String exchange, String routingKey, String message) {
        try {
            channel.basicPublish(exchange, routingKey, null, message.getBytes());
            LOGGER.info(AMQP_MARKER, " [x] Sent '{}' to exchange '{}' with routingKey '{}'.", message, exchange, routingKey);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Envoie un objet JSONisé sur l'exchange partagé avec la routing key spécifiée.
     * @param exchange l'exchange
     * @param routingKey la clé de routage
     * @param object l'objet à envoyer
     */
    public void sendObjectToExchange(String exchange, String routingKey, Object object) {
        try {
            byte[] json = OBJECT_MAPPER.writeValueAsString(object).getBytes();
            channel.basicPublish(exchange, routingKey, null, json);
            LOGGER.info(AMQP_MARKER, " [x] Sent object to exchange '{}' with routingKey '{}': {}.", exchange, routingKey, object.toString());
        } catch (IOException e) {
                throw new RuntimeException(e);
        }
    }

    /**
     * S'abonne à l'exchange partagé en créant une file temporaire exclusive et en la liant
     * à la clé de routage demandée. Le callback sera déclenché lors de la réception de messages.
     * @param exchange l'exchange (doit être le même que celui initialisé)
     * @param bindingKey la clé de binding utilisée pour router vers ce consommateur
     * @param deliverCallback callback de réception
     */
    public void receiveFromExchange(String exchange, String bindingKey, DeliverCallback deliverCallback) {
        try {
            // créer une queue temporaire exclusive pour ce consommateur et binder sur la routing key
            String tmpQueue = channel.queueDeclare().getQueue();
            channel.queueBind(tmpQueue, exchange, bindingKey);
            channel.basicConsume(tmpQueue, true, deliverCallback, consumerTag -> { });
            LOGGER.info(AMQP_MARKER, " [x] Subscribed to exchange '{}' with bindingKey '{}' on tmp queue '{}'.", exchange, bindingKey, tmpQueue);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Lie une queue existante (par ex. une queue de travail durable) à l'exchange partagé avec une routing key.
     * Utile pour relier une queue déclarée via startAmqpClient(...) à un exchange topic/direct partagé.
     */
    public void bindQueueToExchange(String queueName, String exchange, String routingKey) {
        try {
            channel.queueBind(queueName, exchange, routingKey);
            LOGGER.info(AMQP_MARKER, " [x] Bound queue '{}' to exchange '{}' with routingKey '{}'.", queueName, exchange, routingKey);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
