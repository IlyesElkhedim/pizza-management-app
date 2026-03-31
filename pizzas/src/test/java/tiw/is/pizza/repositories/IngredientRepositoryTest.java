package tiw.is.pizza.repositories;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.context.Context;
import tiw.is.context.DefaultContext;
import tiw.is.pizza.entities.Ingredient;
import tiw.is.pizza.exceptions.MustBeInTransactionException;
import tiw.is.pizza.utils.DataGenerator;
import tiw.is.pizza.utils.PersistenceManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IngredientRepositoryTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private final Context context = new DefaultContext();

    private EntityManager em;
    private IngredientRepository repo;
    List<Ingredient> ingredients;

    @BeforeEach
    void setUp() {
        EntityManagerFactory emf = new PersistenceManager().createEntityManagerFactory();
        em = emf.createEntityManager();
        context.bind("/application/persistence/EntityManager", em);
        repo = new IngredientRepository(context);
        ingredients = DataGenerator.generateIngredientLists()[DataGenerator.NB_INGREDIENTS -1];

    }

    @AfterEach
    void tearDown() {
        em.close();
    }

    @Test
    void save() {
        em.getTransaction().begin();
        repo.save(ingredients.get(0));
        repo.save(ingredients.get(1));
        em.getTransaction().commit();
        assertNotNull(em.find(Ingredient.class, ingredients.get(0).getName()));
        assertNotNull(em.find(Ingredient.class, ingredients.get(1).getName()));
    }

    @Test
    void saveAll() {
        em.getTransaction().begin();
        repo.saveAll(ingredients);
        em.getTransaction().commit();
        ingredients.forEach(ingredient -> {
            assertNotNull(em.find(Ingredient.class,  ingredient.getName()));
        });
    }

    @Test
    void failOutsideTransation() {
        assertThrows(MustBeInTransactionException.class, () -> repo.save(ingredients.getFirst()));
    }

    @Test
    void findById() {
        persistGeneratedIngredients();
        assertEquals(ingredients.getLast(), repo.findById(ingredients.getLast().getName()));
    }

    @Test
    void findAll() {
        persistGeneratedIngredients();
        assertEquals(ingredients.size(), repo.findAll().size());
    }

    @Test
    void remove() {
        persistGeneratedIngredients();
        em.getTransaction().begin();
        repo.remove(ingredients.getFirst());
        em.getTransaction().commit();
        assertNull(repo.findById(ingredients.getFirst().getName()));
    }

    @Test
    void removeByName() {
        persistGeneratedIngredients();
        em.getTransaction().begin();
        repo.removeByName(ingredients.getFirst().getName());
        em.getTransaction().commit();
        assertNull(repo.findById(ingredients.getFirst().getName()));
    }

    /**
     * Fonction utilitaire pour les tests de find et remove.
     */
    private void persistGeneratedIngredients() {
        em.getTransaction().begin();
        ingredients.forEach(em::persist);
        em.getTransaction().commit();
    }
}
