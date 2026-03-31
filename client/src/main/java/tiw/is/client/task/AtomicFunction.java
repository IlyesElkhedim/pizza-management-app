package tiw.is.client.task;

import java.lang.reflect.InvocationTargetException;

/**
 * Lambda function qui pourra être incluse dans un <code>Runnable</code>.
 * Expose les exceptions levées par un appel au serveur,
 * ce qui permet de les écrire sans les blocs <code>try</code> / <code>catch</code>.
 * L'API est construite sur le modèle de <code>java.util.function.Function</code>.
 */
@FunctionalInterface
public interface AtomicFunction {
    void runFunction() throws Exception;

    /**
     * Exécute la fonction.
     */
    default void apply() {
        try {
            runFunction();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Concatène deux fonctions.
     * Utilisée dans <code>Scenario</code> pour qu'elles s'exécutent dans la même thread.
     * @param before La fonction à la suite de laquelle la fonction courante sera rajoutée
     * @return Une fonction qui encapsule les deux fonctions
     */
    default AtomicFunction andThen(AtomicFunction before) {
        return () -> {
            before.runFunction();
            this.runFunction();
        };
    }
}
