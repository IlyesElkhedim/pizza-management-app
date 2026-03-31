package tiw.is.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation pour marquer la classe principale d'une application.
 * Déclenche la génération automatique du code d'initialisation du serveur.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Application {
    /**
     * Nom de l'application.
     */
    String name() default "Application";

    /**
     * Packages à scanner pour trouver les composants.
     */
    String[] scanPackages() default {};

    /**
     * Chemin de base dans le contexte.
     */
    String contextPath() default "/application/";
}

