package tiw.is.web.server;

import java.lang.reflect.InvocationTargetException;
import java.util.Map;

/**
 * Interface générique d'un serveur.
 */
public interface IServer {
    /**
     * Méthode de service générique.
     * @param resource Représente le début du "path" dans l'URL ; permet de savoir quel contrôleur interroger.
     * @param command Permet l'aiguillage entre les différentes méthodes du contrôleur
     * @param parameters Paramètres de la méthode
     * @return Une sérialisation de la réponse, ou null si la méthode renvoie <code>void</code>
     * @throws ClassNotFoundException Si le path ne correspond pas à un contrôleur mappé dans l'annuaire
     * @throws IllegalAccessException Si aucune méthode du contrôleur ne correspond à la commande demandée
     * @throws InvocationTargetException En cas d'autre erreur dans le traitement de la requête
     */
    Object processRequest(String resource, String command, Map<String, Object> parameters) throws ClassNotFoundException, InvocationTargetException, IllegalAccessException;
}
