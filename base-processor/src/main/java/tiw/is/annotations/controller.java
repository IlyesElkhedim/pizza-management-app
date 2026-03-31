package tiw.is.annotations;

import java.lang.annotation.*;


@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component(type = COMPONENT_TYPE.CONTROLLER)
public @interface controller {
    String name() default "";
    String contextPath() default "";
    String url() default "";
}
