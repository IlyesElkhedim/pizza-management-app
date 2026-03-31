package tiw.is.client;

import tiw.is.server.implementation.Server;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import tiw.is.client.actor.Admin;
import tiw.is.client.actor.Customer;
import tiw.is.client.actor.Pizzaiolo;

import java.util.HashMap;
import java.util.Map;
import java.util.List;

public class Client {
    private final Server server;
    private final Logger logger = LoggerFactory.getLogger(this.getClass());
    public static final Marker THREAD_MARKER = MarkerFactory.getMarker("THREAD_LIST");

    private boolean isCommandReady;

    public Client(Server server) {
        this.server = server;
        this.isCommandReady = false;
    }

    public Server getServer() {
        return server;
    }
    @SuppressWarnings("checkstyle:methodlength")
    public void run() {
        // Use case admin
        Admin admin = new Admin(server);
        admin.runScenario("initializeMenu", true);

        // Use case pizzaiolo
        // Utiliser la queue de travail partagée 'pizzas_requests' pour la consommation
        Pizzaiolo enzo = new Pizzaiolo(server, "pizzas.request", "pizza.ready", "Enzo");
        enzo.startWorkScenario(2000, 100, "Waiting for pizzas to cook...");
        Pizzaiolo luisa = new Pizzaiolo(server, "pizzas.requests", "pizza.ready", "Luisa");
        luisa.startWorkScenario(1000, 1000, "Who wants a pizza?...");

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

        Customer jawad = new Customer(server, "jm", "Jawad");
        jawad.runScenario("register", true);
        jawad.runScenario("authenticate", true);

        valentin.setPizzaName("Raclette");
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);

        jawad.runScenario("createCommand", true);
        jawad.runScenario("getCommand", true);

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

        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
        valentin.runScenario("removePizzaFromCommand", true);
        valentin.setPizzaName("Orientale");
        valentin.runScenario("createPizza", true);
        valentin.runScenario("addPizzaToCommand", true);
        valentin.setDeliveryDelay(15);
        valentin.runScenario("validateCommand", true);
        valentin.runScenario("createInvoice", true);
        valentin.runScenario("printInvoice", true);
        valentin.runScenario("waitForCommandPickup", false);

        admin.runScenario("listAllCommands", true);

        // Fin de la journée
        admin.runScenario("waitForAllCommandPickUps", true);

        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }

        displayCurrentThreads("All commands picked up");

        enzo.runScenario("stopWorkScenario", true);
        luisa.runScenario("stopWorkScenario", true);

        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
        displayCurrentThreads("End of day");

        admin.runScenario("closeDay", true);

        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }

        displayCurrentThreads("After end of day");
    }

    private void displayCurrentThreads(String stageName) {
        ThreadGroup currentGroup = Thread.currentThread().getThreadGroup();
        int noThreads = currentGroup.activeCount();
        Thread[] lstThreads = new Thread[noThreads];
        currentGroup.enumerate(lstThreads);
        logger.warn(THREAD_MARKER, "Current threads at stage \"{}\":", stageName);
        for (Thread thread : lstThreads) {
            // BRICOLAGE !
            if (thread.getName().startsWith("pool") && stageName.equals("End of day")) {
                thread.interrupt();
                logger.warn(THREAD_MARKER, "{} -> interrupted", thread.getName());
            } else {
                logger.warn(THREAD_MARKER, thread.getName());
            }
        }
    }
}
