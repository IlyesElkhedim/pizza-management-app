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
import tiw.is.pizza.entities.Customer;
import tiw.is.pizza.exceptions.MustBeInTransactionException;
import tiw.is.pizza.utils.DataGenerator;
import tiw.is.pizza.utils.TestPersistenceManager;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CustomerRepositoryTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private final Context context = new DefaultContext();

    private EntityManager em;
    private CustomerRepository repo;
    Customer[] customers;

    @BeforeEach
    void setUp() {
        EntityManagerFactory emf = new TestPersistenceManager().createEntityManagerFactory();
        em = emf.createEntityManager();
        context.bind("/application/persistence/EntityManager", em);

        repo = new CustomerRepository(context);
        customers = DataGenerator.generateCustomers();
    }

    @AfterEach
    void tearDown() {
        em.close();
    }

    @Test
    void save() {
        em.getTransaction().begin();
        Arrays.stream(customers).forEach(repo::save);
        em.getTransaction().commit();
        Arrays.stream(customers).forEach(
                c -> assertNotNull(em.find(Customer.class, c.getLogin()))
        );
    }

    @Test
    void failOutsideTransation() {
        assertThrows(MustBeInTransactionException.class, () -> repo.save(customers[0]));
    }

    @Test
    void findById() {
        persistGeneratedCustomers();
        Arrays.stream(customers).forEach(
          c -> assertEquals(c, repo.findById(c.getLogin()))
        );
    }

    @Test
    void findByName() {
        persistGeneratedCustomers();
        List<Customer> result = repo.findByName(customers[0].getName());
        assertNotNull(result);
        assertTrue(result.contains(customers[0]));
    }

    @Test
    void findAll() {
        persistGeneratedCustomers();
        List<Customer> result = repo.findAll();
        assertNotNull(result);
        assertEquals(customers.length, result.size());
        Arrays.stream(customers).forEach(c -> assertTrue(result.contains(c)));
    }

    /**
     * Fonction utilitaire pour les tests de find et remove.
     */
    private void persistGeneratedCustomers() {
        em.getTransaction().begin();
        Arrays.stream(customers).forEach(em::persist);
        em.getTransaction().commit();
    }
}
