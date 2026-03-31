package tiw.is.web.webserver;

import jakarta.servlet.http.HttpServlet;
import org.apache.catalina.LifecycleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.web.config.ControllerConfig;
import tiw.is.web.server.IDirectory;

import java.util.Map;

/**
 * Convenience class that creates and manages an HTTP endpoint linked to a Directory / PicoContainer.
 * Starts an HTTP endpoint and deploys all servlets in a PicoContainer in the endpoint's Tomcat's context.
 * Also provides methods for starting and stopping Tomcat.
 */
public class WebServer {
    private static final Logger logger = LoggerFactory.getLogger(WebServer.class);
    private final HttpEndpoint endpoint = HttpEndpoint.getInstance();
    private final IDirectory directory;

    /**
     * Starts a server containing all servlets in the related PicoContainer instance.
     * Binds its parameters into the servlet context.
     * @param directory The directory / PicoContainer instance to get the servlets from
     * @param controllerConfigs A Map of the application controller configurations
     */
    //TODO annoter cette classe en tant que composant, pour que le conteneur résolve la dépendance (à lui-même)
    public WebServer(IDirectory directory, Map<String, ControllerConfig> controllerConfigs) {
        this.directory = directory;
        // On place le container dedans pour que les servlets puissent le requêter
        this.endpoint.getContext().getServletContext().setAttribute("directory", directory);
        // On place le container dedans pour que les servlets puissent le requêter
        this.endpoint.getContext().getServletContext().setAttribute("controllerConfigs", controllerConfigs);
        deployAllServletsFromContainer();
        logger.info("WebServer initiated.");
    }

    private void deployAllServletsFromContainer() {
        java.util.List<HttpServlet> servlets = directory.getComponents(HttpServlet.class);

        for(HttpServlet servlet: servlets) {
            // Lire l'annotation @WebServlet pour obtenir l'URL
            // Chercher d'abord sur la classe actuelle, puis sur la superclasse si nécessaire
            Class<?> servletClass = servlet.getClass();
            jakarta.servlet.annotation.WebServlet webServletAnnotation =
                servletClass.getAnnotation(jakarta.servlet.annotation.WebServlet.class);

            // Si pas trouvée, chercher dans la superclasse
            if (webServletAnnotation == null && servletClass.getSuperclass() != null) {
                webServletAnnotation = servletClass.getSuperclass()
                    .getAnnotation(jakarta.servlet.annotation.WebServlet.class);
            }

            String path;
            if (webServletAnnotation != null && webServletAnnotation.value().length > 0) {
                // Utiliser l'URL définie dans @WebServlet
                path = webServletAnnotation.value()[0];
            } else {
                // Fallback : calculer le chemin depuis le nom de la classe
                path = "/" + servlet.getClass().getSimpleName().split("Servlet")[0].toLowerCase();
            }

            logger.info("Deploying servlet {} on HTTP endpoint on path {} ", servlet.getClass().getSimpleName(), path);
            endpoint.addServlet(servlet, path);
        }
    }

    /**
     * Proxies endpoint method to start server.
     * @throws LifecycleException In case of a problem starting the HTTP endpoint
     */
    public void start() throws LifecycleException {
        endpoint.startBatch();
    }

    /**
     * Proxies endpoint method to stop server.
     * @throws LifecycleException In case of a problem starting the HTTP endpoint
     */
    public void stop() throws LifecycleException {
        endpoint.stopBatch();
        //TODO Décommenter pour avoir 30 secondes pour pouvoir tester le serveur manuellement.
        //endpoint.await();
    }
}
