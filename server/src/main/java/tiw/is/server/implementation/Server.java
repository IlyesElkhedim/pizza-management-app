package tiw.is.server.implementation;

import java.util.Map;

public interface Server {

    Object processRequest(String resource, String command, Map<String, Object> parameters)
            throws Exception;
}
