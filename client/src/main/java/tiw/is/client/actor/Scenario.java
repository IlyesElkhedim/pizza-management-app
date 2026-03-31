package tiw.is.client.actor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.client.task.AtomicFunction;

import java.util.List;

/**
 * Gère les scénarios des tâches réalisées par les acteurs.
 * Cette classe est package-private car elle ne doit être accédée que par les instances d'<code>AActor</code>.
 * Une méthode statique génère un <code>Runnable</code> qui peut tourner dans un thread.
 * Une autre méthode statique lance directement le scénario dans un thread séparé.
 */
final class Scenario {
    // On utilise un stackWalker pour récupérer la classe appelante et logger correctement
    private static final StackWalker WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    /**
     * Classe statique...
     */
    private Scenario() {}

    /**
     * Génération à partir d'une tâche simple.
     * @param scenarioTask Une <code>AtomicFunction</code> à encapsuler dans un thread
     * @return Un <code>Runnable</code> prêt à l'emploi
     */
    static Runnable generateScenario(AtomicFunction scenarioTask, String ucName) {
        Logger logger = LoggerFactory.getLogger(WALKER.getCallerClass());
        return () -> {
            try {
                logger.info("Scenario started: {}", Thread.currentThread().getName());
                scenarioTask.apply();
                logger.info("Scenario finished: {}", Thread.currentThread().getName());
            } catch (Exception e) {
                logger.error("ERROR while running Scenario {}:", ucName);
                // Si c'est une RuntimeException qui encapsule une autre exception, on creuse
                Throwable cause = e.getCause();
                if (cause != null) {
                    logger.error("Caused by: {} - {}", cause.getClass().getName(), cause.getMessage());
                    // Si c'est une InvocationTargetException, on va encore plus profond
                    if (cause instanceof java.lang.reflect.InvocationTargetException && cause.getCause() != null) {
                        Throwable rootCause = cause.getCause();
                        logger.error("Root cause: {} - {}", rootCause.getClass().getName(), rootCause.getMessage());
                        for (StackTraceElement stackTraceElement : rootCause.getStackTrace()) {
                            logger.error("  at {}", stackTraceElement.toString());
                        }
                    } else {
                        for (StackTraceElement stackTraceElement : cause.getStackTrace()) {
                            logger.error("  at {}", stackTraceElement.toString());
                        }
                    }
                } else {
                    logger.error(e.getMessage());
                    for (StackTraceElement stackTraceElement : e.getStackTrace()) {
                        logger.error(stackTraceElement.toString());
                    }
                }
                Thread.currentThread().interrupt();
            }
        };
    }

    /**
     * Lance un scénario dans un thread séparé.
     *
     * @param atom Fonction atomique implémentant le scénario
     * @param ucName Nom du use case, qui sera aussi celui du thread
     * @param blocking Si on veut que l'application attende la fin du déroulement du scénario pour passer à la suite
     */
    static synchronized void runScenario(AtomicFunction atom, String ucName, boolean blocking) {
        try {
            Thread scenario = new Thread(Scenario.generateScenario(atom, ucName));
            scenario.setName(ucName);
            scenario.start();
            if (blocking) {
                scenario.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();  // reset interrupt status
//            throw new RuntimeException(e);         // crash with a runtime error
        }
    }

    /**
     * Génération à partir d'une liste de tâches.
     * @param scenarioTasks Une liste d'<code>AtomicFunction</code> à encapsuler dans un thread
     * @return Un <code>Runnable</code> prêt à l'emploi
     */
    Runnable generateScenario(List<AtomicFunction> scenarioTasks) {
        return generateScenario(chainTasks(scenarioTasks), "chained scenario");
    }

    /**
     * Transforme une liste de tâches en une tâche atomique.
     * Permet de mettre plusieurs scénarios dans le même thread.
     * @param tasks Une liste d'<code>AtomicFunction</code>
     * @return Une <code>AtomicFunction</code> simple
     * @throws IllegalStateException Si la liste est vide
     */
    private static AtomicFunction chainTasks(List<AtomicFunction> tasks) {
        return switch (tasks.size()) {
            case 0 -> throw new IllegalStateException("Scenario has no tasks");
            case 1 -> tasks.get(0);
            default -> tasks.stream().reduce(() -> {
            }, AtomicFunction::andThen);
        };
    }
}
