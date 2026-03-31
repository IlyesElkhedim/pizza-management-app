package tiw.is.web.config;

import tiw.is.web.server.IController;

import java.util.Map;

/**
 * Exemple de classe (record) décrivant la configuration d'un contrôleur du web.
 * Peut être adapté pour correspondre au code de votre TP précédent.
 * @param controller L'instance de la classe contrôleur dont cette instance décrit la configuration
 * @param methods Une Map de descriptions des configurations des méthodes de service exposées par le contrôleur,
 *               indexées par les noms avec lesquels elles sont exposées dans les paths des requêtes
 */
public record ControllerConfig (Class<? extends IController> controller, Map<String, ControllerMethodConfig> methods) {}
