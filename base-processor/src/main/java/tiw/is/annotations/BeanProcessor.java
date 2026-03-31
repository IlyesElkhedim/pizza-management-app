package tiw.is.annotations;

import com.squareup.javapoet.*;
import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.TypeMirror;
import javax.tools.JavaFileObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;

@SupportedSourceVersion(SourceVersion.RELEASE_21)
@SupportedAnnotationTypes("tiw.is.annotations.Bean")
public class BeanProcessor extends AbstractProcessor {

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(Bean.class)) {
            if (element.getKind() == ElementKind.METHOD && element.getEnclosingElement() instanceof TypeElement classElement) {
                ExecutableElement method = (ExecutableElement) element;
                generateBeanClass(classElement, method);
            }
        }
        return false;
    }

    private void generateBeanClass(TypeElement classElement, ExecutableElement method) {
        Bean beanAnnotation = method.getAnnotation(Bean.class);
        String beanName = beanAnnotation.name().isEmpty() ? method.getSimpleName().toString() : beanAnnotation.name();
        String beanPath = beanAnnotation.path();
        
        TypeMirror returnType = method.getReturnType();
        String returnTypeName = returnType.toString();
        
        int lastDot = returnTypeName.lastIndexOf('.');
        String packageName = returnTypeName.substring(0, lastDot);
        String simpleName = returnTypeName.substring(lastDot + 1);
        
        ClassName returnClass = ClassName.get(packageName, simpleName);
        
        String generatedClassName = simpleName + "_BeanRegistrar";

        // Classe avec une méthode statique pour enregistrer le bean
        TypeSpec.Builder classBuilder = TypeSpec.classBuilder(generatedClassName)
                .addModifiers(Modifier.PUBLIC);
        
        // Méthode pour enregistrer le bean dans le contexte
        String fullPath = beanPath.endsWith("/") ? beanPath + simpleName : beanPath + "/" + simpleName;

        MethodSpec registerMethod = MethodSpec.methodBuilder("register")
                .addModifiers(Modifier.PUBLIC, Modifier.STATIC)
                .addParameter(returnClass, "instance")
                .addStatement("$T context = tiw.is.context.ContextHolder.getContext()",
                    ClassName.get("tiw.is.context", "Context"))
                .addStatement("context.bind($S, instance)", fullPath)
                .build();

        classBuilder.addMethod(registerMethod);

        TypeSpec beanClass = classBuilder.build();

        // Écrire le fichier dans le même package que la classe app
        String targetPackage = processingEnv.getElementUtils()
                .getPackageOf(classElement).getQualifiedName().toString();

        JavaFile javaFile = JavaFile.builder(targetPackage, beanClass)
                .indent("    ")
                .build();

        try {
            JavaFileObject fileObject = processingEnv.getFiler()
                    .createSourceFile(targetPackage + "." + generatedClassName);
            try (PrintWriter out = new PrintWriter(fileObject.openWriter())) {
                javaFile.writeTo(out);
            }
        } catch (IOException e) {
            processingEnv.getMessager().printMessage(
                javax.tools.Diagnostic.Kind.ERROR,
                "Erreur lors de la génération de " + generatedClassName + ": " + e.getMessage()
            );
        }
    }
}

