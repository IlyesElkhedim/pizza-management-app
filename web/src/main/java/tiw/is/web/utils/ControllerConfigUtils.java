package tiw.is.web.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import tiw.is.web.config.ControllerConfig;
import tiw.is.web.config.ControllerMethodConfig;

import java.io.IOException;
import java.lang.reflect.Parameter;
import java.util.HashMap;
import java.util.Map;

/**
 * Classe utilitaire permettant de faire le lien entre les servlets et les contrôleurs.
 * Cette classe doit être instanciée car elle est liée à une instance de contrôleur.
 */
public class ControllerConfigUtils {
    private final ObjectMapper mapper = new ObjectMapper();
    private final ControllerConfig controllerConfig;

    public ControllerConfigUtils(ControllerConfig controllerConfig) {
        this.controllerConfig = controllerConfig;
    }

    /**
     * Transforme la Map de paramètres d'une requête d'une servlet en une Map de paramètres de contrôleurs.
     * Recherche dans les paramètres de la requête ceux qui correspondent à la méthode du contrôleur appelée.
     * @param request La requête contenant les paramètres
     * @return Une <code>Map&lt;String, Object></code> correspondant à l'interface <code>IController</code>
     * @throws JsonProcessingException Si l'un des paramètres de la méthode appelée n'a pas pu être trouvé / parsé
     * @throws IllegalStateException Si le nom de la méthode dans l'URL de la requête ne correspond à aucune méthode du contrôleur
     */
    public Map<String, Object> getControllerMethodParameterMapFromRequestParameters(HttpServletRequest request) throws JsonProcessingException, IllegalArgumentException {
        Map<String, Object> res = new HashMap<>();
        String controllerMethodName = UrlUtils.getControllerMethodName(request);
        ControllerMethodConfig methodConfig = getControllerMethodConfig(controllerMethodName);

        for(Parameter param: methodConfig.parameters()) {
            Class<?> type = param.getType();
            Object obj = mapper.readValue(request.getParameter(param.getName()), type);
            res.put(param.getName(), obj);
        }
        return res;
    }

    /**
     * Récupère le contenu de la requête, le parse en une Map, et vérifie le contenu de cette Map.
     * Recherche dans les paramètres de la requête ceux qui correspondent à la méthode du contrôleur appelée.
     * @param request La requête contenant les paramètres
     * @return Une <code>Map&lt;String, Object></code> correspondant à l'interface <code>IController</code>
     * @throws IOException Si l'un des paramètres de la méthode appelée n'a pas pu être trouvé / parsé
     * @throws IllegalStateException Si le nom de la méthode dans l'URL de la requête ne correspond
     *      à aucune méthode du contrôleur ou si un paramètre est manquant ou a un type incorrect
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getControllerMethodParameterMapFromRequestPayload(HttpServletRequest request) throws IOException, IllegalArgumentException {
        String controllerMethodName = UrlUtils.getControllerMethodName(request);
        ControllerMethodConfig methodConfig = getControllerMethodConfig(controllerMethodName);
        Map<String, Object> contents = (Map<String, Object>) mapper.readValue(request.getReader(), Map.class);
        // Check contents contains the right method parameters with the right types.
        for(Parameter param: methodConfig.parameters()) {
            Class<?> type = param.getType();
            if (!contents.containsKey(param.getName()) || !contents.get(param.getName()).getClass().isAssignableFrom(type)) {
                throw new IllegalArgumentException("Parameter " + param.getName() + " not present in request or not assignable to " + type.getName() + ".");
            }
        }
        return contents;
    }

    /**
     * Permet de récupérer facilement une description de config de méthode à partir de son nom.
     * @param methodName Le nom exposé par le contrôleur pour interroger la méthode
     * @return La description de la configuration de la méthode correspondant au nom donné
     * @throws IllegalArgumentException Si aucune méthode n'est exposée avec le nom donné
     */
    private ControllerMethodConfig getControllerMethodConfig(String methodName) throws IllegalArgumentException {
        for(Map.Entry<String, ControllerMethodConfig> method: controllerConfig.methods().entrySet()) {
            if(method.getKey().equals(methodName)) return method.getValue();
        }
        throw new IllegalArgumentException("No such method: " + methodName);
    }
}
