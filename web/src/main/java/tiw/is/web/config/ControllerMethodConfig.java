package tiw.is.web.config;

import java.lang.reflect.Parameter;
import java.util.List;

/**
 * Description de la configuration d'une méthode de service exposée par un contrôleur.
 * @param methodName Le nom de la méthode dans la classe contrôleur
 * @param parameters Les paramètres (selon l'API Reflection) de la méthode
 */
public record ControllerMethodConfig(String methodName, List<Parameter> parameters) {}
