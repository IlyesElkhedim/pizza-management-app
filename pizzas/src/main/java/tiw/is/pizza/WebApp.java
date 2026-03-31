package tiw.is.pizza;

import org.apache.catalina.LifecycleException;
import tiw.is.pizza.adapter.ContextDirectoryAdapter;
import tiw.is.server.ServerImpl;
import tiw.is.server.implementation.Server;
import tiw.is.web.server.IDirectory;
import tiw.is.web.webserver.WebServer;

import java.util.Collections;

public class WebApp {

    public static void main(String[] args) throws Exception {
        PizzaApp app = new PizzaApp();
        Server server = app.initServer();

        ServerImpl serverImpl = (ServerImpl) server;
        IDirectory directory = new ContextDirectoryAdapter(serverImpl.getContext());

        // Debug : vérifier combien de servlets sont trouvées
        java.util.List<jakarta.servlet.http.HttpServlet> servlets = directory.getComponents(jakarta.servlet.http.HttpServlet.class);
        for (jakarta.servlet.http.HttpServlet servlet : servlets) {
            // Vérifier l'annotation @WebServlet
            jakarta.servlet.annotation.WebServlet annotation =
                servlet.getClass().getAnnotation(jakarta.servlet.annotation.WebServlet.class);

        }

        WebServer webServer = new WebServer(directory, Collections.emptyMap());

        try {
            webServer.start();

            Thread.currentThread().join();
        } catch (LifecycleException e) {
            System.err.println("Erreur lors du démarrage du serveur web: " + e.getMessage());
            throw e;
        } finally {
            try {
                webServer.stop();
            } catch (LifecycleException e) {
                System.err.println("Erreur lors de l'arrêt du serveur web: " + e.getMessage());
            }
            serverImpl.shutdown();
        }
    }
}

