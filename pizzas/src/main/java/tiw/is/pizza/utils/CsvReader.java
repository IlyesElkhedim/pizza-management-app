package tiw.is.pizza.utils;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * Classe utilitaire permettant de lire un fichier CSV situé dans src/main/resources.
 */
public final class CsvReader {
    /**
     * Classe utilitaire, pas d'instances.
     * Checkstyle pas content sans un constructeur privé.
      */
    private CsvReader() {}

    private static final ClassLoader CLASSLOADER = Thread.currentThread().getContextClassLoader();

    public static BufferedReader readFile(String fileName) {
        InputStream is = CLASSLOADER.getResourceAsStream(fileName);
        assert is != null;
        return new BufferedReader(new InputStreamReader(is));
    }
}
