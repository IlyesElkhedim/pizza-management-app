package tiw.is.pizza.entities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.pizza.utils.DataGenerator;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class PizzaTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    List<Ingredient> [] ingredients;
    Pizza [] pizzas;

    @BeforeEach
    void setUp() {
        logger.info("");
        logger.info("Initiating pizza data...");
        ingredients = DataGenerator.generateIngredientLists();
        pizzas = DataGenerator.generatePizzas();
    }

    @Test
    void getBase() {
        assertEquals("crème", pizzas[0].getBase());
        assertEquals("crème", pizzas[2 * DataGenerator.NB_INGREDIENT_LISTS - 1].getBase());
        assertEquals("tomate", pizzas[2 * DataGenerator.NB_INGREDIENT_LISTS].getBase());
        assertEquals("tomate", pizzas[4 * DataGenerator.NB_INGREDIENT_LISTS - 1].getBase());
    }

    @Test
    void getBasePrice() {
        assertEquals(3, pizzas[0].getBasePrice());
        assertEquals(3, pizzas[2 * DataGenerator.NB_INGREDIENT_LISTS - 1].getBasePrice());
        assertEquals(2, pizzas[2 * DataGenerator.NB_INGREDIENT_LISTS].getBasePrice());
        assertEquals(2, pizzas[4 * DataGenerator.NB_INGREDIENT_LISTS - 1].getBasePrice());
    }

    @Test
    void getName() {
        assertEquals("pizza-creme-0", pizzas[0].getName());
        assertNotNull(pizzas[2 * DataGenerator.NB_INGREDIENT_LISTS - 1].getName());
        assertEquals("pizza-tomate-0", pizzas[2 * DataGenerator.NB_INGREDIENT_LISTS].getName());
        assertNotNull(pizzas[4 * DataGenerator.NB_INGREDIENT_LISTS - 1].getName());
    }

    @Test
    void hasIngredient() {
        assertFalse(pizzas[0].hasIngredient(ingredients[1].getFirst().getName()));
        assertTrue(pizzas[1].hasIngredient(ingredients[1].getFirst().getName()));
        assertTrue(pizzas[4].hasIngredient(ingredients[4].getLast().getName()));
    }

    @Test
    void addIngredient() {
        assertTrue(pizzas[0].addIngredient(new Ingredient("Klug", 20)));
        assertTrue(pizzas[0].hasIngredient("Klug"));

        assertFalse(pizzas[1].addIngredient(pizzas[1].getIngredients().getFirst()));
        assertFalse(pizzas[2].addIngredient(new Ingredient(ingredients[2].getFirst().getName(), 30)));
    }

    @Test
    void removeIngredient() {
        assertFalse(pizzas[0].removeIngredient(new Ingredient(ingredients[1].getFirst().getName(), 0)));
        assertTrue(pizzas[1].removeIngredient(new Ingredient(ingredients[1].getFirst().getName(), 0)));
    }

    @Test
    void getPrice() {
        assertEquals(pizzas[0].getBasePrice(), pizzas[0].getPrice());
        assertEquals(pizzas[1].getBasePrice() + pizzas[1].getIngredients().getFirst().getPrice(), pizzas[1].getPrice());
    }

    @Test
    void setReady() {
        assertDoesNotThrow(() -> pizzas[0].setReady());
    }

    @Test
    void isReady() {
        assertFalse(pizzas[0].isReady());
        pizzas[0].setReady();
        assertTrue(pizzas[0].isReady());
    }

    @Test
    void testEquals() {
        assertEquals(pizzas[0], new PizzaBaseCreme("pizza-creme-0", ingredients[0]));
        assertNotEquals(pizzas[0], new PizzaBaseTomate("pizza-creme-0", ingredients[0]));
        assertNotEquals(pizzas[0], new PizzaBaseCreme("pizza-tomate-0", ingredients[0]));
        assertNotEquals(pizzas[0], pizzas[1]);
        assertNotEquals(pizzas[1], new PizzaBaseCreme(ingredients[1]));
        assertNotEquals(pizzas[1], new PizzaBaseTomate(ingredients[0]));
        assertNotEquals(pizzas[3], new PizzaBaseCreme(ingredients[3].subList(1, ingredients[3].size() - 1)));
    }
}