package tiw.is.pizza.adapter;

import org.picocontainer.*;
import tiw.is.context.Context;
import tiw.is.web.server.IDirectory;

import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class ContextDirectoryAdapter implements IDirectory {

    private final Context context;

    public ContextDirectoryAdapter(Context context) {
        this.context = context;
    }

    @Override
    public Object lookup(String name) {
        return context.lookup(name);
    }

    @Override
    public void bind(Object component, String name) {
        context.bind(name, component);
    }

    @Override
    public void rebind(Object component, String name) {
        context.rebind(name, component);
    }

    @Override
    public void unbind(String name) {
        context.unbind(name);
    }

    @Override
    public Object getComponent(Object componentKeyOrType) {
        if (componentKeyOrType instanceof String) {
            return context.lookup((String) componentKeyOrType);
        }
        return null;
    }

    @Override
    public Object getComponent(Object o, Type type) {
        return null;
    }

    @Override
    public <T> T getComponent(Class<T> componentType) {
        return null;
    }

    @Override
    public <T> T getComponent(Class<T> componentType, Class<? extends Annotation> binding) {
        return null;
    }

    @Override
    public List<Object> getComponents() {
        return new ArrayList<>();
    }

    @Override
    public PicoContainer getParent() {
        return null;
    }

    @Override
    public ComponentAdapter<?> getComponentAdapter(Object componentKey) {
        return null;
    }

    @Override
    public <T> ComponentAdapter<T> getComponentAdapter(Class<T> aClass, NameBinding nameBinding) {
        return null;
    }

    @Override
    public <T> ComponentAdapter<T> getComponentAdapter(Class<T> componentType, Class<? extends Annotation> binding) {
        return null;
    }

    @Override
    public Collection<ComponentAdapter<?>> getComponentAdapters() {
        return new ArrayList<>();
    }

    @Override
    public <T> List<ComponentAdapter<T>> getComponentAdapters(Class<T> componentType) {
        return new ArrayList<>();
    }

    @Override
    public <T> List<ComponentAdapter<T>> getComponentAdapters(Class<T> componentType, Class<? extends Annotation> binding) {
        return new ArrayList<>();
    }

    @Override
    public <T> List<T> getComponents(Class<T> componentType) {
        return context.getComponents(componentType);
    }

    @Override
    public void accept(PicoVisitor visitor) {
    }
}

