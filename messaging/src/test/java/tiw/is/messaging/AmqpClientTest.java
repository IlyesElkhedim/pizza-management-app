package tiw.is.messaging;

import com.rabbitmq.client.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URISyntaxException;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;

import static org.junit.jupiter.api.Assertions.*;
import static tiw.is.messaging.AmqpClient.AMQP_MARKER;

class AmqpClientTest {
    private final Logger logger = LoggerFactory.getLogger(AmqpClient.class);
    private static final String CONN_URI = "amqp://guest:guest@localhost:5672/pizzas";
    private static final ConnectionFactory FACTORY = new ConnectionFactory();
    private final String queueName = "test-queue";
    private AmqpClient amqpClient;

    @BeforeEach
    void setUp() throws URISyntaxException, NoSuchAlgorithmException, KeyManagementException {
        FACTORY.setUri(CONN_URI);
    }

    @AfterEach
    void tearDown() {
        if (amqpClient.getChannel().isOpen()) {
            AmqpClient.stopAmqpClient(amqpClient);
        }
    }

    @Test
    void startAmqpClient() {
        assertDoesNotThrow(() -> {
            amqpClient = AmqpClient.startAmqpClient(queueName);
            logger.info("AMQP client created.");
        });
    }

    @Test
    void stopAmqpClient() {
        amqpClient = AmqpClient.startAmqpClient(queueName);
        assertDoesNotThrow(() -> {
            AmqpClient.stopAmqpClient(amqpClient);
            logger.info("AMQP client stopped.");
        });
    }

    @Test
    void sendText() {
        amqpClient = AmqpClient.startAmqpClient(queueName);
        amqpClient.receive(new DeliverCallback() {
            @Override
            public void handle(String s, Delivery delivery) {}
        });
        assertDoesNotThrow(() -> {
            amqpClient.sendText("Coucou !");
            logger.info("Very important message sent as text.");
        });
    }

    @Test
    void sendObject() {
        amqpClient = AmqpClient.startAmqpClient(queueName);
        amqpClient.receive(new DeliverCallback() {
            @Override
            public void handle(String s, Delivery delivery) {}
        });
        assertDoesNotThrow(() -> {
            amqpClient.sendObject("Coucou !");
            logger.info("Very important message sent as object.");
        });
    }

    @Test
    void receive() {
        amqpClient = AmqpClient.startAmqpClient(queueName);
        amqpClient.receive(new DeliverCallback() {
            @Override
            public void handle(String s, Delivery delivery) throws IOException {
                logger.info("Very important message received: {}.", delivery.getBody());
            }
        });
        amqpClient.sendText("Coucou !");
    }
}
