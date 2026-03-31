package tiw.is.pizza.entities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.pizza.utils.DataGenerator;

import static org.junit.jupiter.api.Assertions.*;

class IngredientTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private Ingredient ingredient;

    @BeforeEach
    void setUp() {
        logger.info("");
        logger.info("Initiating ingredient data...");
        ingredient = DataGenerator.generateIngredients()[0];
    }

    @Test
    void getName() {
        assertEquals("ingrdt-0", ingredient.getName());
    }

    @Test
    void getPrice() {
        assertEquals(0.5f, ingredient.getPrice());
    }

    @Test
    void setPrice() {
        ingredient.setPrice(3);
        assertEquals(3, ingredient.getPrice());
    }

    @Test
    void testEquals() {
        Ingredient ingredient = new Ingredient("ingrdt-0", 10);
        assertEquals(ingredient, this.ingredient);
    }
}