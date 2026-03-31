package tiw.is.context;

import org.picocontainer.DefaultPicoContainer;
import org.picocontainer.MutablePicoContainer;

import java.util.List;

public class DefaultContext implements Context {
    private final MutablePicoContainer pico;

    public DefaultContext() {
        this.pico = new DefaultPicoContainer();
        this.bind("/", this.pico);
    }

    @Override
    public void bind(String name, Object obj) {
        pico.addComponent(name, obj);
    }

    @Override
    public void rebind(String name, Object obj) {
        if (pico.getComponent(name) != null) {
            pico.removeComponent(name);
        }
        pico.addComponent(name, obj);
    }

    @Override
    public void unbind(String name) {
        pico.removeComponent(name);
    }

    @Override
    public void rename(String oldName, String newName) {
        Object obj = pico.getComponent(oldName);
        if (obj != null) {
            pico.removeComponent(oldName);
            pico.addComponent(newName, obj);
        }
    }

    @Override
    public Object lookup(String name) {
        return pico.getComponent(name);
    }

    @Override
    public <T> List<T> getComponents(Class<T> type) {
        // Récupérer tous les composants de PicoContainer et filtrer par type
        List<T> result = new java.util.ArrayList<>();
        List<Object> allComponents = pico.getComponents();

        for (Object component : allComponents) {
            if (type.isInstance(component)) {
                result.add(type.cast(component));
            }
        }
        
        return result;
    }
}
