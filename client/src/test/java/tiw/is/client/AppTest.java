package tiw.is.client;

import org.hibernate.boot.cfgxml.internal.ConfigLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import tiw.is.client.actor.Pizzaiolo;
import tiw.is.client.actor.Customer;
import tiw.is.client.actor.Admin;
import tiw.is.server.implementation.Server;
import tiw.is.web.server.IDirectory;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class AppTest {
    private static final Logger logger = LoggerFactory.getLogger(AppTest.class);
    public static final Marker THREAD_MARKER = MarkerFactory.getMarker("THREAD_LIST");
    Server server;
    @BeforeEach
    void setUp() {
    }

/*
    @Test
    public synchronized void ScenarioTest() throws InterruptedException {

        // Use case admin
        Admin admin = new Admin(server);
        admin.runScenario("initializeMenu", true);

        // Use case pizzaiolo
        Pizzaiolo enzo = new Pizzaiolo(server, "handlerToPizzaiolo1", "pizzaiolo1ToHandler", "Enzo");
        enzo.startWorkScenario(2000, 100, "Waiting for pizzas to cook...");
        Pizzaiolo luisa = new Pizzaiolo(server, "handlerToPizzaiolo2", "pizzaiolo2ToHandler", "Luisa");
        luisa.startWorkScenario(1000, 1000, "Who wants a pizza?...");

        displayCurrentThreads("pizzaiolos waiting");

        // Use cases customer imbriqués
        Customer valentin = new Customer(server, "vs", "Valentin");
        valentin.runScenario("listPizzasFromMenu", true);
        valentin.runScenario("register", true);
        valentin.runScenario("authenticate", true);
        valentin.runScenario("createCommand", true);
        valentin.runScenario("getCommand", true);
        valentin.setPizzaName("Savoyarde");
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);

        displayCurrentThreads("Valentin started");

        Customer jawad = new Customer(server, "jm", "Jawad");
        jawad.runScenario("register", true);
        jawad.runScenario("authenticate", true);

        displayCurrentThreads("Jawad started");

        valentin.setPizzaName("Raclette");
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);

        jawad.runScenario("createCommand", true);
        jawad.runScenario("getCommand", true);

        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);

        jawad.setCurrentBaseName("tomate");
        jawad.setIngredientList(List.of("fromage de chèvre", "miel"));
        jawad.runScenario("createCustomPizza", true);

        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("createPizza", true);

        jawad.runScenario("addPizzaToCommand", true);

        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("createPizza", true);

        jawad.setDeliveryDelay(5);
        jawad.runScenario("validateCommand", true);
        jawad.runScenario("waitForCommandPickup", false);

        displayCurrentThreads("Jawad waiting for command");

        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
//        valentin.runScenario("removePizzaFromCommand", true);
        valentin.setPizzaName("Orientale");
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
        valentin.setDeliveryDelay(15);
        valentin.runScenario("validateCommand", true);
        valentin.runScenario("createInvoice", true);
        valentin.runScenario("printInvoice", true);
        valentin.runScenario("waitForCommandPickup", false);

        displayCurrentThreads("Valentin waiting for command");

        admin.runScenario("listAllCommands", true);

        // Fin de la journée
        admin.runScenario("waitForAllCommandPickUps", true);

        displayCurrentThreads("All commands picked up");

        enzo.runScenario("stopWorkScenario", true);
        luisa.runScenario("stopWorkScenario", true);

        admin.runScenario("closeDay", true);
        displayCurrentThreads("End of day");
    }
*/

    private void displayCurrentThreads(String stageName) {
        ThreadGroup currentGroup = Thread.currentThread().getThreadGroup();
        int noThreads = currentGroup.activeCount();
        Thread[] lstThreads = new Thread[noThreads];
        currentGroup.enumerate(lstThreads);
        logger.warn(THREAD_MARKER, "Current threads at stage \"{}\":", stageName);
        for (Thread thread: lstThreads) {
            logger.warn(THREAD_MARKER, thread.getName());
        }
    }

    @Test
    public void clientTest() {
        assertDoesNotThrow(() -> new Client(server).run());
    }

//    private static IDirectory initDirectory(String directoryClassName) throws ClassNotFoundException,
//            NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
//        Class<?> clazz = Class.forName(directoryClassName);
//        return (IDirectory) clazz.getConstructor().newInstance();
//    }
//
//    private static void initServer(IDirectory directory, String serverBoundName) {
//        directory.deploy(ConfigLoader.load());
//        directory.rebind(serverBoundName, new ServeurBuilder(directory)
//                .initServer()
//                .build());
//    }
}