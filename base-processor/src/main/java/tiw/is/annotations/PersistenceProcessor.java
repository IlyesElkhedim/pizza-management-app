package tiw.is.annotations;

import com.squareup.javapoet.*;
import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.tools.JavaFileObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Set;

@SupportedSourceVersion(SourceVersion.RELEASE_21)
@SupportedAnnotationTypes("tiw.is.annotations.persistence")
public class PersistenceProcessor extends AbstractProcessor {

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(persistence.class)) {
            if (!(element instanceof TypeElement classElement)) {
                continue;
            }
            generatePersistenceSubclass(classElement);
        }
        return false;
    }

    private void generatePersistenceSubclass(TypeElement classElement) {
        String className = classElement.getSimpleName() + "_Persistence";
        String packageName = processingEnv.getElementUtils()
                .getPackageOf(classElement)
                .getQualifiedName()
                .toString();

        ClassName superClass = ClassName.get(packageName, classElement.getSimpleName().toString());
        ClassName componentAnnotation = ClassName.get("tiw.is.annotations", "Component");

        TypeSpec subclass = TypeSpec.classBuilder(className)
                .addModifiers(Modifier.PUBLIC)
                .superclass(superClass)
                .addAnnotation(componentAnnotation)
                .build();

        JavaFile javaFile = JavaFile.builder(packageName, subclass)
                .indent("    ")
                .build();

        try {
            JavaFileObject builderFile =
                    processingEnv.getFiler().createSourceFile(packageName + "." + className);
            try (PrintWriter out = new PrintWriter(builderFile.openWriter())) {
                javaFile.writeTo(out);
            }
        } catch (IOException e) {
            processingEnv.getMessager().printMessage(
                javax.tools.Diagnostic.Kind.ERROR,
                "Erreur génération de " + className + ": " + e.getMessage()
            );
        }
    }
}
