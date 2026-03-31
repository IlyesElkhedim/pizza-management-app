package tiw.is.web.webserver;

import jakarta.servlet.Servlet;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

/**
 * Represents an HTTP endpoint that wraps and programmatically controls a Tomcat instance.
 */
public class HttpEndpoint {

    private static final int PORT = 8080;
    private static final int DELAY = 30;

    private static final Logger log = LoggerFactory.getLogger(HttpEndpoint.class);
    private static HttpEndpoint instance;
    private final Tomcat tomcat;
    private int currentBatchId = 0;
    private boolean started = false;

    private final Context ctx;

    /**
     * Creates a Tomcat server and initiates a context.
     */
    private HttpEndpoint() {
        tomcat = new Tomcat();
        tomcat.setPort(PORT);
        tomcat.getConnector();

        // on utilise le répertoire courant comme répertoire de travail
        ctx = tomcat.addContext("", new File(".").getAbsolutePath());
    }

    /**
     * Retrieves the endpoint instance (singleton), already configured.
     * @return A unique instance of the HTTP endpoint
     */
    public static HttpEndpoint getInstance() {
        if (instance == null) {
            instance = new HttpEndpoint();
        }
        return instance;
    }

    public Context getContext() {
        return ctx;
    }

    /**
     * Starts the tomcat server.
     * @throws LifecycleException In case of a problem with a component in Tomcat's context container
     */
    public void start() throws LifecycleException {
        log.info("Starting tomcat...");
        tomcat.start();
        log.info("Tomcat started");
    }

    /**
     * Starts the Tomcat server if it isn't already running and updates the currentBatchId.
     *
     * @throws LifecycleException In case of a problem with a component in Tomcat's context container
     */
    public synchronized void startBatch() throws LifecycleException {
        currentBatchId++;
        if (!started) {
            log.info("Starting tomcat in batch mode...");
            tomcat.start();
            log.info("Tomcat started in batch mode");
            started=true;
        }
    }

    /**
     * Stops the Tomcat server.
     *
     * @throws LifecycleException In case of a problem with a component in Tomcat's context container
     */
    public void stop() throws LifecycleException {
        log.info("Stopping tomcat...");
        tomcat.stop();
        cleanContext();
        log.info("Tomcat stopped...");
    }

    /**
     * Stops the server after DELAY seconds unless another batch started in between.
     */
    public synchronized void stopBatch() {
        final int lastBatch = currentBatchId;
        new Thread(() -> {
            try {
                Thread.sleep(DELAY * 1000L);
                if (lastBatch == currentBatchId) {
                    log.info("Stopping tomcat in batch mode...");
                    tomcat.stop();
                    cleanContext();
                    log.info("Tomcat stopped in batch mode");
                    started=false;
                }
            } catch (LifecycleException | InterruptedException e) {
                log.warn("Thread stoppant le serveur interrompu");
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    /**
     * Awaits for the Tomcat server to be stopped.
     */
    public void await() {
        log.info("Awaiting Tomcat to stop ...");
        tomcat.getServer().await();
    }

    /**
     * Adds to Tomcat's context (aka deploys) a new servlet
     * @param servlet the servlet to be deployed
     * @param path the servlet's path after Tomcat's context base path
     */
    public void addServlet(Servlet servlet, String path) {
        Tomcat.addServlet(ctx, servlet.getClass().getSimpleName(), servlet);
        ctx.addServletMappingDecoded(path, servlet.getClass().getSimpleName());
    }

    //TODO remove one servlet?

    /**
     * Cleans Tomcat's context when Tomcat is closed.
     * Avoids previous servlet mappings to conflict with future ones.
     */
    private void cleanContext() {
        for(String sm: ctx.findServletMappings()) {
            ctx.removeServletMapping(sm);
        }
    }
}
