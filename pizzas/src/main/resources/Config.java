package tiw.is.server.config;

import java.util.List;

public record Config(
        List<ComponentConfig> persistenceComponents,
        List<ComponentConfig> modelComponents,
        List<ComponentConfig> repositoryComponents,
        List<ComponentConfig> serviceComponents,
        List<ComponentConfig> controllerComponents
) {
    public record ComponentConfig(String className, String factoryType, String factoryMethod) {
    }
}
