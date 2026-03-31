package tiw.is.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation pour déclarer des beans (composants) dans une classe de configuration.
 * Similaire à @Bean de Spring.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.SOURCE)
public @interface Bean {
    /**
     * Nom du bean (optionnel, par défaut c'est le nom de la méthode).
     */
    String name() default "";

    /**
     * Chemin dans le contexte où le bean sera enregistré.
     */
    String path() default "/application/beans/";
}

