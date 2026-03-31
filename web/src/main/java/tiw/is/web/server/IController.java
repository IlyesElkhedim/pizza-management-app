package tiw.is.web.server;

import java.lang.reflect.InvocationTargetException;
import java.util.Map;

/**
 * Interface générique d'un serveur.
 */
public interface IController {
    /**
     * Méthode de service générique.
     * @param command Permet l'aiguillage entre les différentes méthodes du contrôleur
     * @param parameters Paramètres de la méthode
     * @return Une sérialisation de la réponse, ou null si la méthode renvoie <code>void</code>
     * @throws IllegalAccessException Si aucune méthode du contrôleur ne correspond à la commande demandée
     * @throws InvocationTargetException En cas d'autre erreur dans le traitement de la requête
     */
    Object process(String command, Map<String, Object> parameters) throws ClassNotFoundException, InvocationTargetException, IllegalAccessException;
}
