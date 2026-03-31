package tiw.is.web.webserver;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.PrintWriter;
import java.lang.Exception;
import java.lang.Object;
import java.lang.String;
import java.lang.reflect.Method;
import java.util.Map;

import tiw.is.annotations.Component;
import tiw.is.web.server.IController;
import tiw.is.web.server.IDirectory;
import tiw.is.web.config.ControllerConfig;
import tiw.is.web.utils.ControllerConfigUtils;
import tiw.is.web.config.ControllerMethodConfig;
import tiw.is.web.utils.UrlUtils;

/**
 * Exemple de ce à quoi pourrait ressembler une servlet générée pour un contrôleur donné.
 * L'objectif est que les méthodes de service :<br>
 * - parsent les paramètres de la requête en <code>Map<String, Object></String,></code><br>
 * - appellent les méthodes appropriées du contrôleur<br>
 * - renvoient (si besoin) une instance de DTO
 */
@Component
@WebServlet("/admin/*")
public class ExampleServlet extends HttpServlet {
    private final String CONTROLLER_NAME = "admin";

    private final ObjectMapper mapper = new ObjectMapper();
    private IDirectory directory;
    private ControllerConfig controllerConfig;
    private ControllerConfigUtils controllerConfigUtils;

    @Override
    @SuppressWarnings("unchecked")
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
        this.directory = (IDirectory) config.getServletContext().getAttribute("directory");
        this.controllerConfig = ((Map<String, ControllerConfig>)  config.getServletContext().getAttribute("controllerConfigs")).get(CONTROLLER_NAME);
        this.controllerConfigUtils = new ControllerConfigUtils(controllerConfig);
    }

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();
        String controllerMethodName = UrlUtils.getControllerMethodName(req);
        ControllerMethodConfig controllerMethodConfig = controllerConfig.methods().get(controllerMethodName);
        if (controllerMethodConfig == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "No such operation: " + controllerMethodName);
            return;
        }
        try {
            Map<String, Object> params = controllerConfigUtils.getControllerMethodParameterMapFromRequestParameters(req);
            Method actualMethod = controllerConfig.controller().getMethod(controllerMethodName, Map.class);
            actualMethod.setAccessible(true);

            IController controller = getController(req);
            Object res = actualMethod.invoke(controller, params);
            out.println(mapper.writeValueAsString(res));
        } catch (InvalidClassException e) {
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage());
        } catch (Exception e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }

    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String controllerMethodName = UrlUtils.getControllerMethodName(req);
        ControllerMethodConfig controllerMethodConfig = controllerConfig.methods().get(controllerMethodName);
        if (controllerMethodConfig == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "No such operation: " + controllerMethodName);
            return;
        }
        try {
            Map<String, Object> params = controllerConfigUtils.getControllerMethodParameterMapFromRequestParameters(req);
            Method actualMethod = controllerConfig.controller().getMethod(controllerMethodName, Map.class);
            actualMethod.setAccessible(true);

            IController controller = getController(req);
            actualMethod.invoke(controller, params);
            resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
        } catch (InvalidClassException e) {
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage());
        } catch (Exception e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }

    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.sendError(HttpServletResponse.SC_NOT_IMPLEMENTED);
        //TODO faites-vous plaisir...
    }

    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.sendError(HttpServletResponse.SC_NOT_IMPLEMENTED);
        //TODO faites-vous plaisir...
    }

    private IController getController(HttpServletRequest req) throws InvalidClassException {
        IController controller = (IController) this.directory.lookup(CONTROLLER_NAME);
        if (!controller.getClass().isAssignableFrom(controllerConfig.controller())) {
            throw new InvalidClassException("Error: the configuration parameter does not correspond to the controller class.");
        }
        return controller;
    }
}
