package tiw.is.pizza.entities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.pizza.utils.DataGenerator;

import static org.junit.jupiter.api.Assertions.*;

class CommandTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private Command[] commands;

    @BeforeEach
    void setUp() {
        logger.info("");
        logger.info("Initiating command data...");
        commands = DataGenerator.generateCommands();
    }

    @Test
    void getCustomer() {
        assertEquals(DataGenerator.customers[1], commands[1].getCustomer());
        assertNotEquals(commands[2].getCustomer(), commands[3].getCustomer());
    }

    @Test
    void addPizza() {
        Command command = new Command(DataGenerator.customers[0]);
        command.addPizza(DataGenerator.pizzas[0]);
        assertTrue(command.getPizzas().contains(DataGenerator.pizzas[0]));
    }

    @Test
    void removePizza() {
        Command command = new Command(DataGenerator.customers[0]);
        command.addPizza(DataGenerator.pizzas[0]);
        command.removePizza(DataGenerator.pizzas[0]);
        assertFalse(command.getPizzas().contains(DataGenerator.pizzas[0]));
        assertDoesNotThrow(() -> command.removePizza(DataGenerator.pizzas[1]));
    }

    @Test
    void getPizzas() {
        assertNotNull(commands[0].getPizzas());
        assertTrue(commands[0].getPizzas().contains(DataGenerator.pizzas[0]));
    }

    @Test
    void getCreationTime() {
        assertNotNull(commands[0].getCreationTime());
        assertTrue(commands[0].getCreationTime().isBefore(commands[1].getCreationTime()));
    }

    @Test
    void isReady() {
        assertFalse(commands[0].isReady());
        commands[0].getPizzas().getFirst().setReady();
        assertTrue(commands[0].isReady());
    }

    @Test
    void getPrice() {
        assertEquals(commands[0].getPrice(), commands[0].getPizzas().getFirst().getPrice());
    }
}