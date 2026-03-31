package tiw.is.server;

import tiw.is.server.implementation.Server;

public class PizzaServer {

    public static Server createServer() throws Exception {
        return new ServerImpl();
    }
}
