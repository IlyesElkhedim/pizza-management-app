package tiw.is.pizza.scenario;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.context.Context;
import tiw.is.context.DefaultContext;
import tiw.is.pizza.dto.CommandDto;
import tiw.is.pizza.dto.CustomerDto;
import tiw.is.pizza.dto.PizzaDto;
import tiw.is.pizza.handlers.CommandHandler;
import tiw.is.pizza.model.Menu;
import tiw.is.pizza.repositories.CommandRepository;
import tiw.is.pizza.repositories.CustomerRepository;
import tiw.is.pizza.repositories.IngredientRepository;
import tiw.is.pizza.repositories.PizzaRepository;
import tiw.is.pizza.services.CommandService;
import tiw.is.pizza.services.CustomerService;
import tiw.is.pizza.services.MenuService;
import tiw.is.pizza.utils.PersistenceManager;

import javax.naming.NameAlreadyBoundException;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CompleteScenarioTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());
    private final EntityManagerFactory emf = new PersistenceManager().createEntityManagerFactory();
    private final EntityManager em  = emf.createEntityManager();
    private CustomerService customerService;
    private MenuService menuService;
    private CommandService commandService;
    private final Context context = new DefaultContext();

    @BeforeEach
    void setUp() {
        context.bind("/application/persistence/EntityManager", em);
        context.bind("/application/beans/Menu", new Menu());
        context.bind("/application/beans/IngredientRepository", new IngredientRepository(context));
        context.bind("/application/beans/CustomerRepository", new CustomerRepository(context));
        context.bind("/application/beans/CommandRepository", new CommandRepository(context));
        context.bind("/application/beans/PizzaRepository", new PizzaRepository(context));
        context.bind("/application/beans/CommandHandler", new CommandHandler(context));
        customerService = new CustomerService(context);
        menuService = new MenuService(context);
        commandService = new CommandService(context);
    }

    @AfterEach
    void tearDown() {
        em.close();
    }

    @Test
    void completeScenario() {
        assertDoesNotThrow(() -> {
            // Initialisation du menu par les administrateurs de l'application
            em.getTransaction().begin();
            menuService.initMenu();
            em.getTransaction().commit();
            assertFalse(menuService.listPizzasFromMenu().isEmpty());
            logger.info("Menu created.");

            // Création, modification et authentification d'un client
            em.getTransaction().begin();
            try {
                customerService.registerCustomer("lmedini", "Lionel Médini");
            } catch (NameAlreadyBoundException ignored) {}
            customerService.updateCustomer(new CustomerDto("lmedini", "Lionel"));

            em.getTransaction().commit();
            CustomerDto customerDto = customerService.authenticateCustomer("lmedini", "Lionel");
            assertNotNull(customerDto);
            logger.info("Customer created and authenticated: {}", customerDto);

            // Création d'une pizza du menu
            em.getTransaction().begin();
            PizzaDto pizzaDto =  menuService.createPizzaFromMenu("Savoyarde");
            em.getTransaction().commit();
            assertNotNull(menuService.reloadPizza(pizzaDto));

            // Création d'une commande
            em.getTransaction().begin();
            CommandDto commandDto = commandService.createCommand(customerDto);
            assertNotNull(commandService.reloadCommandDto(commandDto));
            em.getTransaction().commit();
            assertTrue(commandService.getAllCommands().contains(commandDto));
            logger.info("Command {} successfully created at {}", commandDto.id(), commandDto.creation());

            // Ajout d'une pizza à la commande
            em.getTransaction().begin();
            commandService.addPizzaToCommand(commandDto, pizzaDto);
            em.getTransaction().commit();
            commandDto = commandService.reloadCommandDto(commandDto);
            assertEquals(1, commandDto.pizzas().size());
            assertTrue(commandDto.pizzas().contains(pizzaDto));
            logger.info("Pizza {} successfully added to command {}.", pizzaDto.id(), commandDto.id());

            // Modification de la commande
            em.getTransaction().begin();
            commandService.removePizzaFromCommand(commandDto, pizzaDto);
            menuService.addIngredientToPizza(pizzaDto, "oeuf");
            commandService.addPizzaToCommand(commandDto, pizzaDto);
            em.getTransaction().commit();
            commandDto = commandService.reloadCommandDto(commandDto);
            assertEquals(1, commandDto.pizzas().size());
            assertTrue(commandDto.pizzas().getFirst().ingredients().stream().anyMatch(i -> i.name().equals("oeuf")));
            logger.info("Command {} successfully modified.", commandDto.id());

            // Validation de la commande par le client
            em.getTransaction().begin();
            commandService.validateCommand(commandDto, true);
            em.getTransaction().commit();
            logger.info("Command {} validated at {}.", commandDto.id(), LocalDateTime.now());

            // Commande prête
            assertFalse(commandService.isCommandReady(commandDto));
            em.getTransaction().begin();
            commandService.markAsFinished(commandDto);
            em.getTransaction().commit();
            commandDto = commandService.reloadCommandDto(commandDto); // Mise à jour du DTO
            assertTrue(commandService.isCommandReady(commandDto));
            assertTrue(commandDto.pizzas().stream().allMatch(PizzaDto::ready));
            logger.info("Command {} is ready at {}.", commandDto.id(), LocalDateTime.now());

            // Vérification
            assertTrue(commandService.getAllCommandsForCustomer(customerDto).contains(commandDto));
            assertTrue(commandService.getAllCommands().contains(commandDto));
            logger.info("Command {} successfully stored.", commandDto.id());
        });
    }
}