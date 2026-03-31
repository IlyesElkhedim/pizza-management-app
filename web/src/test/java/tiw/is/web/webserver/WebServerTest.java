package tiw.is.web.webserver;

import junit.framework.TestCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tiw.is.web.server.IDirectory;
import tiw.is.web.config.ControllerConfig;
import tiw.is.web.config.ControllerMethodConfig;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WebServerTest extends TestCase {
    private final Logger logger = LoggerFactory.getLogger( WebServerTest.class );
    private IDirectory directory;
    private Map<String, ControllerConfig> controllerConfigs = new HashMap<>();


    public void setUp() throws Exception {
        super.setUp();

    }

    public void tearDown() throws Exception {
        super.tearDown();
    }

    public void testStart() {
    }

    public void testStop() {
    }

    ControllerConfig getCustomerControllerConfig() {
        return null;
    }

}