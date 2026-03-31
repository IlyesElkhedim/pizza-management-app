package tiw.is.web.utils;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;

/**
 * Classe utilitaire qui parse les URLs des requêtes.
 */
public class UrlUtils {
    private UrlUtils() {}

    /**
     * Renvoie le premier élément de l'URL d'une requête après le contexte.
     * @param request La requête
     * @return Un String correspondant au path de base du contrôleur
     */
    public static String getControllerName(HttpServletRequest request) {
        return getUrl(request)[0];
    }

    /**
     * Renvoie le deuxième élément de l'URL d'une requête après le contexte.
     * @param request La requête
     * @return Un String correspondant au nom de la méthode du contrôleur
     */
    public static String getControllerMethodName(HttpServletRequest request) {
        return getUrl(request)[1];
    }

    /**
     * Renvoie la fin de l'URL d'une requête (sans les paramètres URLEncoded.
     * @param request La requête
     * @return Un tableau de String correspondant aux path parameters, ou vide
     */
    public static String[] getPathParameters(HttpServletRequest request) {
        String[] res = getUrl(request);
        if (res.length < 3) {
            return new String[0];
        }
        return Arrays.copyOfRange(res, 2, res.length - 1);
    }

    /**
     * Permet de retrouver la fin de l'URL (après l'URL du contexte) -> indépendant de l'URL de déploiement.
     * @param request La requête
     * @return Un tableau de String représentant les différents éléments de l'URL de la requête, sans les paramètres dans l'URL
     */
    private static String[] getUrl(HttpServletRequest request) {
        return request.getRequestURI().replace(request.getContextPath(), "").split("\\?")[0].split("/");
    }
}
