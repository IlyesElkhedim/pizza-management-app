package tiw.is.pizza.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Uses an in-memory H2 Database for tests */
public class TestPersistenceManager extends PersistenceManager {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    public TestPersistenceManager() {
        setDbUrl("jdbc:h2:mem:pizzas-db");
        setDdlStrategy("create");
    }
}
