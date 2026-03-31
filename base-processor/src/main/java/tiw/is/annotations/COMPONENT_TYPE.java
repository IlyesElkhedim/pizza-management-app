package tiw.is.annotations;

public enum COMPONENT_TYPE {
    CONTROLLER("controller", 1),
    DATA("data", 2),
    PERSISTENCE("persistence", 3),
    SERVICE("service", 4);

    private int value = -1;
    private final String overridedName;

    COMPONENT_TYPE(String name, int value) {
        this.overridedName = name;
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    @Override
    public String toString() {
        return "COMPONENT_TYPE{" +
                "name='" + overridedName + '\'' +
                '}';
    }
}
