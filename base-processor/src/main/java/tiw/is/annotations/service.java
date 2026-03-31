package tiw.is.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;


@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component(type = COMPONENT_TYPE.SERVICE)
public @interface service {
    String name() default "";
    String category() default "";
    String componentConfig() default "";
}
