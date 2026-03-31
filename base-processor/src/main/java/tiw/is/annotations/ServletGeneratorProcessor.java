package tiw.is.annotations;

import com.github.mustachejava.DefaultMustacheFactory;
import com.github.mustachejava.Mustache;
import com.github.mustachejava.MustacheFactory;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.TypeMirror;
import javax.tools.JavaFileObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.*;

@SupportedAnnotationTypes("tiw.is.annotations.controller")
@SupportedSourceVersion(SourceVersion.RELEASE_21)
public class ServletGeneratorProcessor extends AbstractProcessor {

    private final MustacheFactory mf = new DefaultMustacheFactory();

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(controller.class)) {
            if (!(element instanceof TypeElement classElement)) {
                continue;
            }
            generateServlet(classElement);
        }
        return false;
    }

    private void generateServlet(TypeElement classElement) {
        controller controllerAnnotation = classElement.getAnnotation(controller.class);
        String controllerName = controllerAnnotation.name();
        String servletUrl = controllerAnnotation.url();

        if (controllerName == null || controllerName.isEmpty()) {
            controllerName = classElement.getSimpleName().toString();
        }

        if (servletUrl == null || servletUrl.isEmpty()) {
            servletUrl = "/" + controllerName.toLowerCase();
        }

        String packageName = processingEnv.getElementUtils()
                .getPackageOf(classElement)
                .getQualifiedName()
                .toString();

        String servletClassName = classElement.getSimpleName() + "Servlet";

        Map<String, List<MethodInfo>> methodsByHttpMethod = new HashMap<>();
        List<MethodInfo> allMethods = new ArrayList<>();

        collectAnnotatedMethods(classElement, methodsByHttpMethod, allMethods);

        Map<String, Object> data = new HashMap<>();
        data.put("packageName", packageName);
        data.put("servletClassName", servletClassName);
        data.put("servletUrl", servletUrl);
        data.put("controllerName", controllerName);

        List<Map<String, Object>> allMethodsData = new ArrayList<>();
        for (MethodInfo method : allMethods) {
            Map<String, Object> methodData = new HashMap<>();
            methodData.put("methodName", method.methodName);
            methodData.put("methodNameCap", capitalizeFirst(method.methodName));
            methodData.put("path", method.path);
            methodData.put("httpMethod", method.httpMethod);
            methodData.put("isVoid", method.isVoid);
            allMethodsData.add(methodData);
        }
        data.put("allMethods", allMethodsData);

        try {
            Mustache mustache = mf.compile("servlet.mustache");
            StringWriter writer = new StringWriter();
            mustache.execute(writer, data).flush();
            String servletCode = writer.toString();

            JavaFileObject file = processingEnv.getFiler()
                    .createSourceFile(packageName + "." + servletClassName);
            try (PrintWriter out = new PrintWriter(file.openWriter())) {
                out.print(servletCode);
            }

            processingEnv.getMessager().printMessage(
                javax.tools.Diagnostic.Kind.NOTE,
                "Generated servlet: " + servletClassName + " for controller: " + controllerName
            );
        } catch (IOException e) {
            processingEnv.getMessager().printMessage(
                javax.tools.Diagnostic.Kind.ERROR,
                "Error generating servlet: " + e.getMessage()
            );
        }
    }

    private void collectAnnotatedMethods(TypeElement typeElement,
                                        Map<String, List<MethodInfo>> methodsByHttpMethod,
                                        List<MethodInfo> allMethods) {
        for (Element enclosed : typeElement.getEnclosedElements()) {
            if (enclosed.getKind() == ElementKind.METHOD) {
                ExecutableElement method = (ExecutableElement) enclosed;
                ControllerMethod annotation = method.getAnnotation(ControllerMethod.class);

                if (annotation != null) {
                    String httpMethod = annotation.httpMethod().toUpperCase();
                    String path = annotation.path();
                    String methodName = method.getSimpleName().toString();
                    boolean isVoid = method.getReturnType().toString().equals("void");

                    MethodInfo methodInfo = new MethodInfo(methodName, path, httpMethod, isVoid);

                    methodsByHttpMethod.computeIfAbsent(httpMethod, k -> new ArrayList<>())
                            .add(methodInfo);
                    allMethods.add(methodInfo);
                }
            }
        }

        TypeMirror superclass = typeElement.getSuperclass();
        if (superclass.getKind() == javax.lang.model.type.TypeKind.DECLARED) {
            Element superElement = processingEnv.getTypeUtils().asElement(superclass);
            if (superElement instanceof TypeElement superTypeElement) {
                String superName = superTypeElement.getQualifiedName().toString();
                if (!superName.equals("java.lang.Object") && !superName.startsWith("java.")) {
                    collectAnnotatedMethods(superTypeElement, methodsByHttpMethod, allMethods);
                }
            }
        }
    }

    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }

    private static class MethodInfo {
        private final String methodName;
        private final String path;
        private final String httpMethod;
        private final boolean isVoid;

        MethodInfo(String methodName, String path, String httpMethod, boolean isVoid) {
            this.methodName = methodName;
            this.path = path;
            this.httpMethod = httpMethod;
            this.isVoid = isVoid;
        }
    }
}

