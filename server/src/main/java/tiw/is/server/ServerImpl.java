package tiw.is.server;

import org.picocontainer.Startable;
import tiw.is.context.Context;
import tiw.is.context.ContextHolder;
import tiw.is.context.DefaultContext;
import tiw.is.server.implementation.Server;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ServerImpl implements Server {

    private final DefaultContext context;
    private final List<Startable> managedComponents = new ArrayList<>();

    public ServerImpl() {
        context = new DefaultContext();
        // Initialiser le ContextHolder pour que les composants générés puissent y accéder
        // Vérifier d'abord si ce n'est pas déjà fait (cas des tests ou multi-serveurs)
        try {
            ContextHolder.initialize(context);
        } catch (IllegalStateException e) {
            // Déjà initialisé, on utilise le contexte existant
            // Ou on pourrait aussi faire ContextHolder.clear() puis initialize()
        }
    }

    /**
     * Récupère le contexte du serveur.
     */
    public Context getContext() {
        return context;
    }

    /**
     * Configure et enregistre un composant dans le serveur.
     */
    public void configureComponent(Class<?> clazz) throws Exception {
        String simpleName = clazz.getSimpleName();

        // Instanciation
        Object instance = createInstance(clazz);

        // Cycle de vie : appeler start() si le composant implémente Startable
        if (instance instanceof Startable) {
            Startable startable = (Startable) instance;
            startable.start();
            managedComponents.add(startable); // Garder référence pour shutdown
        }

        // Déterminer le chemin de binding
        String path = determineBindingPath(simpleName);

        // Enregistrer dans le contexte (remplacer si existe)
        registerInContext(path, instance, simpleName);
    }

    private Object createInstance(Class<?> clazz) throws Exception {
        try {
            // Essayer constructeur avec Context
            return clazz.getDeclaredConstructor(Context.class).newInstance(context);
        } catch (NoSuchMethodException e) {
            // Sinon constructeur par défaut
            return clazz.getDeclaredConstructor().newInstance();
        }
    }


    private String determineBindingPath(String simpleName) {
        // Extraire le nom de base (avant le premier _)
        String baseName = simpleName.split("_")[0];

        // Déterminer le préfixe selon le type
        String prefix;
        if (simpleName.contains("_Persistence") || simpleName.equals("EntityManager")) {
            prefix = "/application/persistence/";
        } else if (simpleName.contains("_Controller")) {
            prefix = "/application/";
        } else {
            // Tous les autres (services, repositories, utils, etc.)
            prefix = "/application/beans/";
        }

        return prefix + baseName;
    }

    private void registerInContext(String path, Object instance, String className) {
        try {
            Object existing = context.lookup(path);
            if (existing != null) {
                context.unbind(path);
            }
            context.bind(path, instance);
        } catch (Exception e) {
            System.err.println("  Erreur lors de l'enregistrement de " + className + ": " + e.getMessage());
            throw new RuntimeException("Échec de l'enregistrement de " + className, e);
        }
    }


    public Object processRequest(String resource, String command, Map<String, Object> parameters) throws Exception {
        String controllerName = capitalize(resource) + "Controller";
        String controllerPath = "/application/" + controllerName;

        Object controller = context.lookup(controllerPath);
        if (controller == null) {
            throw new RuntimeException("Controller introuvable : " + controllerPath);
        }

        try {
            Method method = controller.getClass().getMethod("process", String.class, Map.class);
            return method.invoke(controller, command, parameters);
        } catch (NoSuchMethodException e) {
            throw new RuntimeException("Méthode 'process' introuvable sur " + controller.getClass().getSimpleName(), e);
        } catch (java.lang.reflect.InvocationTargetException e) {
            // Propager l'exception métier originale
            throw (Exception) e.getCause();
        }
    }

    /**
     * Arrête proprement tous les composants gérés par le serveur.
     * Appelle stop() sur tous les composants dans l'ordre inverse du démarrage (LIFO).
     */
    public void shutdown() {

        // Arrêter dans l'ordre inverse (LIFO - Last In First Out)
        for (int i = managedComponents.size() - 1; i >= 0; i--) {
            try {
                managedComponents.get(i).stop();
            } catch (Exception e) {
                System.err.println("  Erreur lors de l'arrêt d'un composant: " + e.getMessage());
            }
        }

        managedComponents.clear();
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
