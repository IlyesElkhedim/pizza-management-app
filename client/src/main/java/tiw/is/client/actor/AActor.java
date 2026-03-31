package tiw.is.client.actor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import tiw.is.client.task.AtomicFunction;
import tiw.is.server.implementation.Server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Classe de base pour tous les types d'acteurs.
 */
public abstract class AActor implements IActor {
    protected final Logger logger = LoggerFactory.getLogger(this.getClass());
    protected final Marker processingMarker = MarkerFactory.getMarker("COMMAND_PROCESSING");
    protected final Server server;
    protected final String name;
    protected final Map<String, Object> params = new HashMap<>();
    protected final Map<String, AtomicFunction> atoms = new HashMap<>();

    protected AActor(Server server, String name) {
        this.server = server;
        this.name = name;
        initAtoms();
    }

    protected abstract void initAtoms();

    @Override
    public synchronized void runScenario(String ucName, boolean blocking) {
        Scenario.runScenario(atoms.get(ucName), ucName + " (" + this.name + ")", blocking);
    }

    public List<String> getAvailableScenarios() {
        return new ArrayList<>(atoms.keySet());
    }

    public void addScenario(String name, AtomicFunction function) {
        atoms.put(name, function);
    }

    public void removeScenario(String name) {
        atoms.remove(name);
    }
}
