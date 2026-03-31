package tiw.is.pizza.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tiw.is.context.Context;
import tiw.is.context.DefaultContext;
import tiw.is.pizza.dto.CustomerDto;
import tiw.is.pizza.repositories.CustomerRepository;
import tiw.is.pizza.utils.DataGenerator;
import tiw.is.pizza.utils.PersistenceManager;

import javax.naming.NameAlreadyBoundException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class CustomerServiceTest {
    private final EntityManagerFactory emf = new PersistenceManager().createEntityManagerFactory();
    private final EntityManager em  = emf.createEntityManager();
    private CustomerService customerService;
    private CustomerDto[] customers;
    private final Context context = new DefaultContext();

    @BeforeEach
    void setUp() {
        context.bind("/application/persistence/EntityManager", em);
        context.bind("/application/beans/CustomerRepository", new CustomerRepository(context));

        customerService = new CustomerService(context);
        customers = Arrays.stream(DataGenerator.generateCustomers()).map(CustomerDto::fromEntity).toArray(CustomerDto[]::new);
    }

    @AfterEach
    void tearDown() {
        em.close();
    }

    @Test
    void registerCustomer() {
        em.getTransaction().begin();
        Arrays.stream(customers).forEach(
                customerDto -> assertDoesNotThrow(
                    () -> customerService.registerCustomer(customerDto.login(), customerDto.name()))
        );
        em.getTransaction().commit();
        Arrays.stream(customers).forEach(
                customerDto -> assertNotNull(customerService.reloadCustomerDto(customerDto))
        );
    }

    @Test
    void updateCustomer() {
        em.getTransaction().begin();
        Arrays.stream(customers).forEach(c -> {
            try {
                customerService.registerCustomer(c.login(), c.name());
            } catch (NameAlreadyBoundException e) {
                fail(e);
            }
        });
        em.getTransaction().commit();
        em.getTransaction().begin();
        Arrays.stream(customers).forEach(c -> {
            String newName = c.name() + "*";
            assertDoesNotThrow(() -> {
                CustomerDto customerDto = new CustomerDto(c.login(), newName);
                customerService.updateCustomer(customerDto);
                assertEquals(newName, customerService.reloadCustomerDto(customerDto).name());
            });
        });
        em.getTransaction().commit();

    }

    @Test
    void authenticateCustomer() {
        em.getTransaction().begin();
        Arrays.stream(customers).forEach(customerDto -> {
            try {
                customerService.registerCustomer(customerDto.login(), customerDto.name());
            } catch (NameAlreadyBoundException e) {
                fail(e);
            }
        });
        em.getTransaction().commit();
        Arrays.stream(customers).forEach(customerDto1 ->
            assertDoesNotThrow(() -> {
                CustomerDto customerDto = customerService.authenticateCustomer(customerDto1.login(), customerDto1.name());
                assertEquals(customerDto, customerService.reloadCustomerDto(customerDto1));
            })
        );
    }
}
