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
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.entities.PizzaBaseTomate;
import tiw.is.pizza.exceptions.MustBeInTransactionException;
import tiw.is.pizza.utils.DataGenerator;
import tiw.is.pizza.utils.PersistenceManager;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class PizzaRepositoryTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private final Context context = new DefaultContext();

    private EntityManager em;
    private PizzaRepository repo;
    Pizza [] pizzas;

    @BeforeEach
    void setUp() {
        EntityManagerFactory emf = new PersistenceManager().createEntityManagerFactory();
        em = emf.createEntityManager();
        context.bind("/application/persistence/EntityManager", em);
        repo = new PizzaRepository(context);
        pizzas = DataGenerator.generatePizzas();
    }

    @AfterEach
    void tearDown() {
        em.close();
    }

    @Test
    void save() {
        assertThrows(MustBeInTransactionException.class, () -> repo.save(new PizzaBaseTomate()));
        em.getTransaction().begin();
        Pizza pizza = repo.save(new PizzaBaseTomate());
        Arrays.stream(pizzas).forEach(repo::save);
        em.getTransaction().commit();
        Arrays.stream(pizzas).forEach(p -> assertNotNull(em.find(Pizza.class, p.getId())));
        assertNotNull(em.find(Pizza.class, pizza.getId()));
    }

    @Test
    void findById() {
        assertNull(repo.findById(pizzas[0].getId()));
        persistGeneratedPizzas();
        Arrays.stream(pizzas).forEach(p -> assertNotNull(repo.findById(p.getId())));
    }

    @Test
    void findAll() {
        persistGeneratedPizzas();
        assertEquals(pizzas.length, repo.findAll().size());
    }

    @Test
    void remove() {
        persistGeneratedPizzas();
        repo.remove(pizzas[0]);
        assertNull(em.find(Pizza.class, pizzas[0].getId()));
        repo.remove(pizzas[1].getId());
        assertNull(em.find(Pizza.class, pizzas[1].getId()));
    }

    @Test
    void findByIngredientName() {
        // persistGeneratedPizzas();
        // TODO fix findByIngredient
//        assertEquals(4, repo.findByIngredient(pizzas[4].getIngredients().getLast().getName()).size());
    }

    /**
     * Fonction utilitaire pour les tests de find et remove.
     */
    private void persistGeneratedPizzas() {
        Arrays.stream(pizzas).forEach(p -> {
            logger.info("Saving : {}", p.toString());
                    em.getTransaction().begin();
                    em.persist(p);
                    em.getTransaction().commit();
        });
    }
}
