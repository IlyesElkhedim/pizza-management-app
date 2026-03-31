package tiw.is.pizza.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tiw.is.context.Context;
import tiw.is.context.DefaultContext;
import tiw.is.pizza.dto.IngredientDto;
import tiw.is.pizza.dto.PizzaDto;
import tiw.is.pizza.model.Menu;
import tiw.is.pizza.repositories.IngredientRepository;
import tiw.is.pizza.repositories.PizzaRepository;
import tiw.is.pizza.utils.PersistenceManager;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class MenuServiceTest {
    private final EntityManagerFactory emf = new PersistenceManager().createEntityManagerFactory();
    private final EntityManager em  = emf.createEntityManager();
    private MenuService menuService;
    private final Context context = new DefaultContext();

    @BeforeEach
    void setUp() {
        context.bind("/application/persistence/EntityManager", em);
        context.bind("/application/beans/Menu", new Menu());
        context.bind("/application/beans/IngredientRepository", new IngredientRepository(context));
        context.bind("/application/beans/PizzaRepository", new PizzaRepository(context));
        menuService = new MenuService(context);
    }

    @AfterEach
    void tearDown() {
        em.close();
    }

    @Test
    void initMenu() {
        em.getTransaction().begin();
        assertDoesNotThrow(() -> menuService.initMenu());
        em.getTransaction().commit();
        menuService.getIngredients().forEach(
                ingredientDto -> assertNotNull(menuService.reloadIngredient(ingredientDto))
        );
    }

    @Test
    void addIngredientToMenu() {
        em.getTransaction().begin();
        menuService.initMenu();
        IngredientDto ingredientDto = new IngredientDto("Klug", 10f);
        menuService.addIngredientToMenu(ingredientDto);
        em.getTransaction().commit();
        assertNotNull(menuService.reloadIngredient(ingredientDto));
    }

    @Test
    void removeIngredientFromMenu() {
        em.getTransaction().begin();
        menuService.initMenu();
        em.getTransaction().commit();
        em.getTransaction().begin();
        menuService.removeIngredientFromMenu("origan");
        em.getTransaction().commit();
        assertFalse(menuService.listIngredientsFromMenu().contains("origan"));
    }

    @Test
    void listIngredientsFromMenu() {
        em.getTransaction().begin();
        menuService.initMenu();
        em.getTransaction().commit();
        assertTrue(menuService.listIngredientsFromMenu().contains("origan"));
        assertTrue(menuService.listIngredientsFromMenu().contains("fromage bleu"));
    }

    @Test
    void listPizzasFromMenu() {
        em.getTransaction().begin();
        menuService.initMenu();
        em.getTransaction().commit();
        assertEquals(25, menuService.listPizzasFromMenu().size());
    }

    @Test
    void createPizzaFromMenu() {
        em.getTransaction().begin();
        menuService.initMenu();
        PizzaDto pizzaDto = menuService.createPizzaFromMenu("Savoyarde");
        em.getTransaction().commit();
        assertNotNull(pizzaDto);
        assertEquals("Savoyarde", pizzaDto.name());
        assertEquals("crème", pizzaDto.base());
        assertTrue(pizzaDto.ingredients().contains(new IngredientDto("lardons", 3f)));
    }

    @Test
    void createCustomPizza() {
        String[] ingredientNames = {"mozzarella","lardons","oignons","pommes de terre","fromage à tartiflette"};
        em.getTransaction().begin();
        menuService.initMenu();
        PizzaDto pizzaDto = menuService.createCustomPizza("tomate", Arrays.stream(ingredientNames).toList());
        em.getTransaction().commit();
        assertNotNull(pizzaDto);
        assertEquals("tomate", pizzaDto.base());
        assertTrue(pizzaDto.ingredients().contains(new IngredientDto("lardons", 3f)));
    }

    @Test
    void initiateEmptyPizza() {
        em.getTransaction().begin();
        PizzaDto pizzaDto = menuService.initiateEmptyPizza("crème");
        em.getTransaction().commit();
        assertNotNull(pizzaDto);
        assertEquals("crème", pizzaDto.base());
    }

    @Test
    void addIngredientToPizza() {
        String[] ingredientNames = {"mozzarella","lardons","oignons","pommes de terre","fromage à tartiflette"};
        em.getTransaction().begin();
        menuService.initMenu();
        PizzaDto pizzaDto = menuService.createCustomPizza("tomate", Arrays.stream(ingredientNames).toList());
        menuService.addIngredientToPizza(pizzaDto, "oeuf");
        em.getTransaction().commit();
        pizzaDto = menuService.reloadPizza(pizzaDto);
        assertTrue(pizzaDto.ingredients().contains(new IngredientDto("oeuf", 2f)));
    }

    @Test
    void removeIngredientFromPizza() {
        em.getTransaction().begin();
        menuService.initMenu();
        PizzaDto pizzaDto = menuService.createPizzaFromMenu("Savoyarde");
        menuService.removeIngredientFromPizza(pizzaDto, "lardons");
        em.getTransaction().commit();
        pizzaDto = menuService.reloadPizza(pizzaDto);
        assertFalse(pizzaDto.ingredients().contains(new IngredientDto("lardons", 3f)));
    }
}
