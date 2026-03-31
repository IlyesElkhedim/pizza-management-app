package tiw.is.pizza.model;

import org.junit.jupiter.api.Test;
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.exceptions.NoSuchPizzaBaseException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MenuTest {
    private final Menu menu = new Menu();

    @Test
    void readIngredients() {
        menu.readIngredients();
        assertEquals(31, menu.getIngredients().size());
        assertEquals(2.5f, menu.getIngredients().get("emmental").getPrice());
    }

    @Test
    void readPizzas() {
        menu.readIngredients();
        menu.readPizzas();
        assertEquals(25, menu.getPizzas().size());
        assertEquals("PizzaBaseCreme", menu.getPizzas().get("Norvégienne").baseClass().getSimpleName());
        assertEquals(4, menu.getPizzas().get("Reine").ingredients().size());
        assertTrue(menu.getPizzas().get("4 fromages").ingredients().contains(menu.getIngredients().get("fromage de chèvre")));
    }

    @Test
    void readAllMenu() {
        menu.readAllMenu();
        assertEquals(31, menu.getIngredients().size());
        assertEquals(25, menu.getPizzas().size());
    }

    @Test
    void createPizzaFromTemplate() {
        menu.readAllMenu();
        Pizza pizza = menu.createPizzaFromTemplate("Norvégienne");
        assertNotNull(pizza);
        assertEquals("crème", pizza.getBase());
        assertEquals(9, pizza.getPrice());
    }

    @Test
    void createCustomPizza() {
        menu.readIngredients();
        assertThrows(NoSuchPizzaBaseException.class,
                () -> menu.createCustomPizza("Nutella", new ArrayList<>())
        );
        assertDoesNotThrow(
                () -> menu.createCustomPizza("crème", new ArrayList<>())
        );
        List<String> ingredientNames = new ArrayList<>();
        ingredientNames.add("emmental");
        ingredientNames.add("chorizo");
        assertDoesNotThrow(
                () -> menu.createCustomPizza("tomate", ingredientNames)
        );
    }
}
