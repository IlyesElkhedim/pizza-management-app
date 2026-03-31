package tiw.is.pizza.entities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.pizza.utils.DataGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CustomerTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private Customer[] customers;

    @BeforeEach
    void setUp() {
        logger.info("");
        logger.info("Initiating customer data...");
        customers = DataGenerator.generateCustomers();
    }

    @Test
    void getLogin() {
        assertEquals("cstmr-0", customers[0].getLogin());
        assertEquals("cstmr-1", customers[1].getLogin());
        assertEquals("cstmr-2", customers[2].getLogin());
    }

    @Test
    void getName() {
        assertEquals("Customer #0", customers[0].getName());
        assertEquals("Customer #1", customers[1].getName());
        assertEquals("Customer #2", customers[2].getName());
    }

    @Test
    void setName() {
        customers[0].setName("Preskovitch");
        assertEquals("Preskovitch", customers[0].getName());
    }
}
