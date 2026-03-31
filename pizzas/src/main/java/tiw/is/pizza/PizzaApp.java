package tiw.is.pizza;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.reflections.Reflections;
import org.reflections.scanners.Scanners;
import tiw.is.context.Context;
import tiw.is.context.ContextHolder;
import tiw.is.pizza.handlers.CommandHandler;
import tiw.is.pizza.repositories.CommandRepository;
import tiw.is.pizza.utils.PersistenceManager;
import tiw.is.server.implementation.Server;
import tiw.is.server.ServerImpl;
import tiw.is.annotations.Bean;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class PizzaApp {

    private static final String[] COMPONENT_PACKAGES = {
            "tiw.is.pizza.utils",
            "tiw.is.pizza.model",
            "tiw.is.pizza.repositories",
            "tiw.is.pizza.handlers",
            "tiw.is.pizza.services",
            "tiw.is.pizza.controllers",
    };

    @Bean(name = "EntityManager", path = "/application/persistence/")
    public EntityManager createEntityManager() {
        PersistenceManager pm = new PersistenceManager();
        EntityManagerFactory emf = pm.createEntityManagerFactory();
        return emf.createEntityManager();
    }

    public Server initServer() throws Exception {
        ServerImpl server = new ServerImpl();

        registerEntityManager();

        loadAllComponents(server);

        return server;
    }

    /**
     * Crée et enregistre l'EntityManager dans le contexte
     */
    private void registerEntityManager() {
        EntityManager em = createEntityManager();

        if (em == null) {
            throw new RuntimeException("Échec de la création de l'EntityManager !");
        }

        Context context = ContextHolder.getContext();
        context.bind("/application/persistence/EntityManager", em);

        // Vérification
        Object emCheck = context.lookup("/application/persistence/EntityManager");
        if (emCheck == null) {
            throw new RuntimeException("EntityManager non trouvé dans le contexte après enregistrement !");
        }
    }

    /**
     * Crée et enregistre le CommandHandler dans le contexte
     */
    private void registerCommandHandler() {
        Context context = ContextHolder.getContext();

        // Récupérer le CommandRepository depuis le contexte
        CommandRepository commandRepo = (CommandRepository) context.lookup("/application/beans/CommandRepository");

        if (commandRepo == null) {
            throw new RuntimeException("CommandRepository non trouvé dans le contexte !");
        }

        // Créer le CommandHandler
        CommandHandler commandHandler = new CommandHandler(context);

        // Enregistrer dans le contexte
        context.bind("/application/beans/CommandHandler", commandHandler);

    }


    /**
     * Charge tous les composants depuis les packages définis
     */
    private void loadAllComponents(ServerImpl server) throws Exception {

        for (String pkg : COMPONENT_PACKAGES) {

            List<Class<?>> components = scanComponentsInPackage(pkg);
            List<Class<?>> sortedComponents = sortComponentsByPriority(components);

            for (Class<?> clazz : sortedComponents) {
                server.configureComponent(clazz);
            }

        }
    }

    /**
     * Scanne un package pour trouver toutes les classes _Component
     */
    private List<Class<?>> scanComponentsInPackage(String packageName) {
        Reflections reflections = new Reflections(packageName, Scanners.SubTypes);

        return reflections.getAll(Scanners.SubTypes)
                .stream()
                .map(this::loadClass)
                .filter(clazz -> clazz.getSimpleName().endsWith("_Component"))
                .collect(Collectors.toList());
    }

    /**
     * Charge une classe par son nom
     */
    private Class<?> loadClass(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Impossible de charger la classe: " + className, e);
        }
    }

    /**
     * Trie les composants par priorité de chargement
     * 1. TransactionManager (doit être chargé en premier)
     * 2. Repositories et Model
     * 3. Services
     * 4. Controllers
     */
    private List<Class<?>> sortComponentsByPriority(List<Class<?>> components) {
        return components.stream()
                .sorted(Comparator.comparingInt(this::getComponentPriority))
                .collect(Collectors.toList());
    }

    /**
     * Détermine la priorité d'un composant (plus petit = chargé en premier)
     */
    private int getComponentPriority(Class<?> clazz) {
        String name = clazz.getSimpleName();

        if (name.contains("TransactionManager")) return 0;
        if (name.contains("Menu") && !name.contains("Service")) return 1;
        if (name.contains("Repository") || name.contains("_Data")) return 2;
        if (name.contains("Service") || name.contains("_Service")) return 3;
        if (name.contains("Controller")) return 4;

        return 5; // Autres composants
    }
}
