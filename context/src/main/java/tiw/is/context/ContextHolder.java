package tiw.is.context;

/**
 * Conteneur statique du {@link Context} principal de l'application.
 * <p>
 * Il est initialisé une seule fois au démarrage, puis accessible
 * globalement pour tous les composants générés ou manuels.
 */
public final class ContextHolder {

    private static Context context;

    private ContextHolder() {
        // Empêche l'instanciation
    }

    /**
     * Initialise le contexte global.
     * <p>
     * Cette méthode doit être appelée une seule fois au démarrage de l'application.
     *
     * @param ctx le contexte à stocker
     */
    public static void initialize(Context ctx) {
        if (context != null) {
            throw new IllegalStateException("Le contexte a déjà été initialisé !");
        }
        if (ctx == null) {
            throw new IllegalArgumentException("Le contexte ne peut pas être nul.");
        }
        context = ctx;
    }

    /**
     * Retourne le contexte global de l'application.
     *
     * @return le contexte initialisé
     */
    public static Context getContext() {
        if (context == null) {
            throw new IllegalStateException("Le contexte n'a pas encore été initialisé !");
        }
        return context;
    }

    /**
     * Réinitialise le contexte (utile uniquement pour les tests).
     */
    public static void clear() {
        context = null;
    }
}
