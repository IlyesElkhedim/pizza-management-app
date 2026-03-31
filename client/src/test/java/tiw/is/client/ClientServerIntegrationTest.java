package tiw.is.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tiw.is.context.ContextHolder;
import tiw.is.context.DefaultContext;
import tiw.is.pizza.PizzaApp;
import tiw.is.context.Context;
import tiw.is.pizza.controllers.AdminController;
import tiw.is.pizza.controllers.CustomerController;
import tiw.is.pizza.controllers.PizzaioloController;
import tiw.is.pizza.entities.Customer;
import tiw.is.pizza.services.CommandService;
import tiw.is.pizza.services.CustomerService;
import tiw.is.pizza.services.MenuService;
import tiw.is.server.implementation.Server;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ClientServerIntegrationTest {

    private Client client;

    private final Context context = new DefaultContext();

    @BeforeEach
    void setUp() throws Exception {
        // Initialisation des services et controllers (similaire à CompleteScenarioTest)
        var emf = new tiw.is.pizza.utils.PersistenceManager().createEntityManagerFactory();
        var em = emf.createEntityManager();
        context.bind("/application/persistence/EntityManager", em);
        context.bind("/application/beans/Menu", new tiw.is.pizza.model.Menu());
        context.bind("/application/beans/IngredientRepository", new
                tiw.is.pizza.repositories.IngredientRepository(context));
        context.bind("/application/beans/CustomerRepository", new tiw.is.pizza.repositories.CustomerRepository(context));
        context.bind("/application/beans/CommandRepository", new tiw.is.pizza.repositories.CommandRepository(context));
        context.bind("/application/beans/PizzaRepository", new tiw.is.pizza.repositories.PizzaRepository(context));
        context.bind("/application/beans/CommandHandler", new tiw.is.pizza.handlers.CommandHandler(context));
        context.bind("/application/beans/CustomerService", new CustomerService(context));
        context.bind("/application/beans/MenuService", new MenuService(context));
        context.bind("/application/beans/CommandService", new CommandService(context));
        context.bind("/application/CustomerController", new CustomerController(context));
        context.bind("/application/AdminController", new AdminController(context));
        context.bind("/application/PizzaioloController", new PizzaioloController(context));

        PizzaApp app = new PizzaApp();

        // Création de l'implémentation du serveur
        Server server = app.initServer();

        // Création du client
        client = new Client(server);
    }

    @Test
    void testCompleteClientScenario() {
        assertDoesNotThrow(() -> {
            // 1. Initialiser le menu
            client.getServer().processRequest("admin", "initializeMenu", new HashMap<>());

            // 2. Créer un client
            Customer customer = new Customer("Test", "Client");
            var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            String customerJson = mapper.writeValueAsString(customer);

            Map<String, Object> registerParams = new HashMap<>();
            registerParams.put("customer", customerJson);
            client.getServer().processRequest("customer", "register", registerParams);

            // 3. Authentification
            Map<String, Object> authParams = new HashMap<>();
            authParams.put("login", "Test");
            authParams.put("name", "Client");
            String authenticatedCustomer = client.getServer().processRequest("customer", "authenticate", authParams).toString();
            assertNotNull(authenticatedCustomer);

            // 4. Créer une pizza
            Map<String, Object> pizzaParams = new HashMap<>();
            pizzaParams.put("pizzaTemplateName", "Savoyarde");
            String pizzaJson = client.getServer().processRequest("customer", "createPizzaFromMenu", pizzaParams).toString();
            assertNotNull(pizzaJson);

            // 5. Créer une commande
            Map<String, Object> commandParams = new HashMap<>();
            commandParams.put("customer", authenticatedCustomer);
            String commandJson = client.getServer().processRequest("customer", "createCommand", commandParams).toString();
            assertNotNull(commandJson);

            // 6. Ajouter pizza à la commande
            Map<String, Object> addPizzaParams = new HashMap<>();
            addPizzaParams.put("command", commandJson);
            addPizzaParams.put("pizza", pizzaJson);
            client.getServer().processRequest("customer", "addPizzaToCommand", addPizzaParams);

            // 7. Valider la commande
            Map<String, Object> validateParams = new HashMap<>();
            validateParams.put("command", commandJson);
            validateParams.put("paymentDone", true);
            client.getServer().processRequest("customer", "validateCommand", validateParams);

            // 8. Vérifier si la commande est prête
            boolean isReady = Boolean.parseBoolean(client.getServer().processRequest("customer", "isCommandReady", validateParams).toString());
            assertFalse(isReady); // devrait être faux avant préparation

            // 9. Marquer comme prête
            client.getServer().processRequest("pizzaiolo", "markCommandAsReady", validateParams);

            // 10. Vérification finale
            isReady = Boolean.parseBoolean(client.getServer().processRequest("customer", "isCommandReady", validateParams).toString());
            assertTrue(isReady);
        });
    }
}
