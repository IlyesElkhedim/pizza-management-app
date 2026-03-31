package tiw.is.client;

import tiw.is.pizza.PizzaApp;
import tiw.is.server.implementation.Server;
import tiw.is.server.ServerImpl;

public final class App {

    private App() {}

    public static void main(String[] args) throws Exception {

        PizzaApp app = new PizzaApp();
        Server server = app.initServer();
        Client client = new Client(server);
        client.run();
    }
}
