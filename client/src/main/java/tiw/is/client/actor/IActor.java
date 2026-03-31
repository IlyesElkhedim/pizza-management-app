package tiw.is.client.actor;

import tiw.is.client.task.AtomicFunction;

import java.util.List;

/**
 * Interface qui désigne un utilisateur du système d'information de la pizzéria.
 * Chaque acteur est à l'origine d'au moins un CU du système.
 * Il interagit avec le serveur jusqu'à ce que le CU soit terminé.
 */
public interface IActor {

    /**
     * Exécute le scénario lié à un use case.
     * <strong>Cette méthode est supposée se dérouler dans un thread séparé.</strong>
     * @param ucName Nom du use case, supposé présent dans la classe d'implémentation
     * @param blocking Si on veut que l'application attende la fin du déroulement du scénario pour passer à la suite
     * @throws InterruptedException Si le thread a été arrêté
     */
    void runScenario(String ucName, boolean blocking) throws InterruptedException;

    /**
     * Liste les noms des scénarios disponibles pour cet acteur.
     * @return Une liste de noms de scénarios
     */
    List<String> getAvailableScenarios();

    /**
     * Ajoute un scénario à l'acteur.
     * @param name Nom du scénario
     * @param function Fonction atomique implémentant le scénario
     */
    void addScenario(String name, AtomicFunction function);

    /**
     * Supprime un scénario de l'acteur.
     * @param name Nom du scénario à supprimer
     */
    void removeScenario(String name);
}
