package tiw.is.server.config;

import java.util.List;
import java.util.Map;

public record Config(Map<String, List<ComponentConfig>> componentsByCategory) {

    public record ComponentConfig(String className, String factoryType, String factoryMethod, String category) {}

    public void addComponent(ComponentConfig comp) {
        componentsByCategory
                .computeIfAbsent(comp.category(), k -> new java.util.ArrayList<>())
                .add(comp);
    }

    public List<ComponentConfig> getComponents(String category) {
        return componentsByCategory.getOrDefault(category, java.util.Collections.emptyList());
    }
}

