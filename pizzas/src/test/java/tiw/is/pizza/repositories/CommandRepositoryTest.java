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
import tiw.is.pizza.entities.Command;
import tiw.is.pizza.entities.Customer;
import tiw.is.pizza.exceptions.MustBeInTransactionException;
import tiw.is.pizza.utils.DataGenerator;
import tiw.is.pizza.utils.PersistenceManager;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class CommandRepositoryTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private final Context context = new DefaultContext();
    private EntityManager em;
    private CustomerRepository customerRepository;
    private CommandRepository repo;
    Customer[] customers;
    Command[] commands;

    @BeforeEach
    void setUp() {
        EntityManagerFactory emf = new PersistenceManager().createEntityManagerFactory();
        em = emf.createEntityManager();

        context.bind("/application/persistence/EntityManager", em);

        customerRepository = new CustomerRepository(context);
        repo = new CommandRepository(context);
        customers = DataGenerator.generateCustomers();
        commands = DataGenerator.generateCommands();
    }

    @AfterEach
    void tearDown() {
        em.close();
    }

    @Test
    void save() {
        assertThrows(MustBeInTransactionException.class, () -> repo.save(new Command(new Customer("test", "Test"))));
        em.getTransaction().begin();
        Arrays.stream(customers).forEach(customerRepository::save);
        Arrays.stream(commands).forEach(repo::save);
        em.getTransaction().commit();
        Arrays.stream(commands).forEach(c -> assertNotNull(em.find(Command.class, c.getId())));
    }

    @Test
    void findById() {
        persistGeneratedCommands();
        Arrays.stream(commands).forEach(c -> assertNotNull(repo.findById(c.getId())));
    }

    @Test
    void findAll() {
        persistGeneratedCommands();
        assertEquals(commands.length, repo.findAll().size());
    }

    @Test
    void findByCustomer() {
        persistGeneratedCommands();
        assertEquals(1, repo.findByCustomer(customers[0].getLogin()).size());
    }

    /**
     * Fonction utilitaire pour les tests de find et remove.
     */
    private void persistGeneratedCommands() {
        em.getTransaction().begin();
        Arrays.stream(customers).forEach(customerRepository::save);
        Arrays.stream(commands).forEach(c -> {
            logger.info("Saving : {}", c.toString());
            em.persist(c);
        });
        em.getTransaction().commit();
    }
}