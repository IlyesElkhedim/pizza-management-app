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
import tiw.is.pizza.handlers.CommandHandler;
import tiw.is.pizza.repositories.*;
import tiw.is.pizza.utils.DataGenerator;
import tiw.is.pizza.utils.PersistenceManager;

import javax.naming.NameAlreadyBoundException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static tiw.is.pizza.utils.DataGenerator.NB_COMMANDS;

class InvoiceServiceTest {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());
    private final EntityManagerFactory emf = new PersistenceManager().createEntityManagerFactory();
    private final EntityManager em = emf.createEntityManager();
    private MenuService menuService;
    private CommandService commandService;
    private InvoiceService invoiceService;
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
        context.bind("/application/beans/Menu", new tiw.is.pizza.model.Menu());
        context.bind("/application/beans/IngredientRepository", new IngredientRepository(context));
        context.bind("/application/beans/CustomerRepository", new CustomerRepository(context));
        context.bind("/application/beans/CommandRepository", new CommandRepository(context));
        context.bind("/application/beans/InvoiceRepository", new InvoiceRepositoryImpl());
        context.bind("/application/beans/PizzaRepository", new PizzaRepository(context));
        context.bind("/application/beans/CommandHandler", new CommandHandler(context));

        CustomerService customerService = new CustomerService(context);
        menuService = new MenuService(context);
        commandService = new CommandService(context);
        invoiceService = new InvoiceService(context);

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
    void createInvoice() {
        Arrays.stream(commandDtos).forEach(commandDto -> {
            try {
                assertNotNull(invoiceService.createInvoice(commandDto));
            } catch (Exception e) {
                fail(e);
            }
        });
    }

//    @Test
//    void printInvoice() {
//        Arrays.stream(commandDtos).forEach(commandDto -> {
//            try {
//                InvoiceDto invoiceDto = invoiceService.createInvoice(commandDto);
//                assertNotNull(invoiceDto);
//                String invoiceString = invoiceService.printInvoice(invoiceDto.id().toString());
//                assertNotNull(invoiceString);
//                logger.info("\n" + invoiceString);
//            } catch (Exception e) {
//                fail(e);
//            }
//        });
//    }

//    @Test
//    void getInvoice() {
//        Arrays.stream(commandDtos).forEach(commandDto -> {
//            try {
//                InvoiceDto invoiceDto = invoiceService.createInvoice(commandDto);
//                assertNotNull(invoiceDto);
//                InvoiceDto retrievedInvoiceDto = invoiceService.getInvoice(invoiceDto.id().toString());
//                assertNotNull(retrievedInvoiceDto);
//                assertEquals(invoiceDto.id(), retrievedInvoiceDto.id());
//                assertEquals(invoiceDto.commandDto().id(), retrievedInvoiceDto.commandDto().id());
//            } catch (Exception e) {
//                fail(e);
//            }
//        });
//    }

    @Test
    void getAllInvoices() {
        Arrays.stream(commandDtos).forEach(commandDto -> {
            try {
                assertNotNull(invoiceService.createInvoice(commandDto));
            } catch (Exception e) {
                fail(e);
            }
        });
        var allInvoices = invoiceService.getAllInvoices();
        for (int i = 0; i < commandDtos.length; i++) {
            int finalI = i;
            assertTrue(allInvoices.stream().anyMatch(invoiceDto -> invoiceDto.commandDto().id().equals(commandDtos[finalI].id())));
        }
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