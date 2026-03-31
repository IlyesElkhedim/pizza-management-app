package tiw.is.pizza.services;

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
import tiw.is.pizza.exceptions.PizzaAlreadyCookedException;
import tiw.is.pizza.model.Menu;
import tiw.is.pizza.repositories.CommandRepository;
import tiw.is.pizza.repositories.CustomerRepository;
import tiw.is.pizza.repositories.IngredientRepository;
import tiw.is.pizza.repositories.PizzaRepository;
import tiw.is.pizza.utils.DataGenerator;
import tiw.is.pizza.utils.PersistenceManager;

import javax.naming.NameAlreadyBoundException;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

import static tiw.is.pizza.services.CommandService.PREPARATION_DELAY;
import static tiw.is.pizza.utils.DataGenerator.NB_COMMANDS;

class CommandServiceTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());
    private final EntityManagerFactory emf = new PersistenceManager().createEntityManagerFactory();
    private final EntityManager em = emf.createEntityManager();
    private MenuService menuService;
    private CommandService commandService;
    private CustomerDto[] customerDtos;
    CommandDto[] commandDtos;
    private final Context context = new DefaultContext();

    private final String[] pizzaNames = {
            "Curry", "Marguerita", "Savoyarde", "Pêcheur", "Saumon", "Napolitaine", "Végétarienne", "Grecque",
            "Romaine", "Kebab", "Jambon", "Barbecue", "Mexicaine", "Royale", "Reine", "Boisée", "4 fromages",
            "Orientale", "Thonata", "Norvégienne", "Raclette", "Campione", "Chèvre Miel", "Chorizo", "Chèvre"
    };

    @BeforeEach
    void setUp() {
        context.bind("/application/persistence/EntityManager", em);
        context.bind("/application/beans/Menu", new Menu());
        context.bind("/application/beans/IngredientRepository", new IngredientRepository(context));
        context.bind("/application/beans/CustomerRepository", new CustomerRepository(context));
        context.bind("/application/beans/CommandRepository", new CommandRepository(context));
        context.bind("/application/beans/PizzaRepository", new PizzaRepository(context));

        CustomerService customerService = new CustomerService(context);
        menuService = new MenuService(context);
        commandService = new CommandService(context);

        em.getTransaction().begin();

        // Initialisation du menu
        menuService.initMenu();

        // Initialisation, sauvegarde et récupération des clients
        customerDtos = Arrays.stream(DataGenerator.generateCustomers())
                .map(CustomerDto::fromEntity).toArray(CustomerDto[]::new);
        Arrays.stream(customerDtos).forEach(
                customer -> {
                    try {
                        customerService.registerCustomer(customer.login(), customer.name());
                    } catch (NameAlreadyBoundException e) {
                        throw new RuntimeException(e);
                    }
                });

        // Initialisation et sauvegarde des commandes
        commandDtos = generateCommandDtos();
        em.getTransaction().commit();
    }

    @AfterEach
    void tearDown() {
        em.close();
    }

    @Test
    void createCommand() {
        em.getTransaction().begin();
        CommandDto commandDto = commandService.createCommand(customerDtos[0]);
        em.getTransaction().commit();

        assertDoesNotThrow(() -> {
            assertNotNull(commandService.reloadCommandDto(commandDto));
        });
    }

    @Test
    void addPizzaToCommand() {
        em.getTransaction().begin();
        assertDoesNotThrow(() -> {
            for (int i = 0; i < commandDtos.length; i++) {
                commandService.addPizzaToCommand(commandDtos[i], menuService.createPizzaFromMenu(pizzaNames[(i+1) % pizzaNames.length]));
            }
        });
        em.getTransaction().commit();
        commandDtos = commandService.getAllCommands().toArray(new CommandDto[0]);
        Arrays.stream(commandDtos).forEach(commandDto -> {
            assertEquals(commandDto.pizzas().getLast(), commandService.reloadCommandDto(commandDto).pizzas().getLast());
        });

        em.getTransaction().begin();
        assertDoesNotThrow(() -> {
            commandService.markAsFinished(commandDtos[0]);
        });
        em.getTransaction().commit();
        commandDtos[0] = commandService.reloadCommandDto((commandDtos[0]));
        assertTrue(commandService.isCommandReady(commandDtos[0]));
        em.getTransaction().begin();
        assertThrows(PizzaAlreadyCookedException.class, () -> {
            commandService.addPizzaToCommand(commandDtos[0], menuService.createPizzaFromMenu(pizzaNames[1]));
        });
        em.getTransaction().commit();
    }

    @Test
    void isCommandReady() {
        em.getTransaction().begin();
        Arrays.stream(commandDtos).forEach(commandDto -> {
            assertFalse(commandService.isCommandReady(commandDto));
            assertDoesNotThrow(() -> {
                commandService.addPizzaToCommand(commandDto, menuService.createPizzaFromMenu("Chèvre"));
            });
            commandService.validateCommand(commandDto, true);
        });
        Arrays.stream(commandDtos).forEach(commandDto -> {
            commandService.markAsFinished(commandDto);
            assertTrue(commandService.isCommandReady(commandDto));
        });
        em.getTransaction().commit();

    }

    @Test
    void markAsFinished() {
        em.getTransaction().begin();
        Arrays.stream(commandDtos).forEach(commandDto -> {
            assertDoesNotThrow(() -> commandService.markAsFinished(commandDto));
        });
        em.getTransaction().commit();
        Arrays.stream(commandDtos).forEach(command -> {
            assertTrue(commandService.isCommandReady(command));
        });
    }

    @Test
    void validateCommand() {
        em.getTransaction().begin();
        assertThrows(IllegalStateException.class,
                () -> commandService.validateCommand(commandDtos[0], false)
        );
        assertDoesNotThrow(
                () -> commandService.validateCommand(commandDtos[0], true)
        );
        em.getTransaction().commit();
        try {
            Thread.sleep(PREPARATION_DELAY * 1000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void getUnfinishedCommands() {
        List<CommandDto> unfinishedCommands = commandService.getUnfinishedCommands();
        Arrays.stream(commandDtos).forEach(commandDto -> {
            assertEquals(commandDtos.length, unfinishedCommands.size());
            assertTrue(unfinishedCommands.stream().map(CommandDto::id).toList().contains(commandDto.id()));
        });
        em.getTransaction().begin();
        Arrays.stream(commandDtos).forEach(commandDto -> {
            commandService.markAsFinished(commandDto);
        });
        em.getTransaction().commit();
        assertTrue(commandService.getUnfinishedCommands().isEmpty());
    }

    @Test
    void getAllCommands() {
        List<CommandDto> allCommandDtos = commandService.getAllCommands();
        Arrays.stream(commandDtos).forEach(commandDto -> {
            assertEquals(commandDtos.length, allCommandDtos.size());
            assertTrue(allCommandDtos.stream().map(CommandDto::id).toList().contains(commandDto.id()));
        });
    }

    private CommandDto[] generateCommandDtos() {
        CommandDto[] commandDtos = new CommandDto[NB_COMMANDS];
        for (int i = 0; i < NB_COMMANDS; i++) {
            CustomerDto customer = customerDtos[i % customerDtos.length];
            commandDtos[i] = commandService.createCommand(customer);
            for (int j = 0; j <= i; j++) {
                try {
                    commandService.addPizzaToCommand(
                            commandDtos[i],
                            menuService.reloadPizza(menuService.createPizzaFromMenu(pizzaNames[j % pizzaNames.length]))
                    );
                } catch (Exception ignored) {}
            }
        }
        return commandDtos;
    }
}
