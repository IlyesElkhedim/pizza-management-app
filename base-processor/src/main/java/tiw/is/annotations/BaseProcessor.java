package tiw.is.annotations;

import com.squareup.javapoet.*;
import tiw.is.context.ContextHolder;
import tiw.is.context.Context;

import javax.annotation.processing.*;
import javax.lang.model.element.*;
import javax.lang.model.SourceVersion;
import javax.tools.JavaFileObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;

@SupportedAnnotationTypes("tiw.is.annotations.Component")
@SupportedSourceVersion(SourceVersion.RELEASE_21)
public class BaseProcessor extends AbstractProcessor {

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {

        for (TypeElement annotation : annotations) {
            for (Element element : roundEnv.getElementsAnnotatedWith(annotation)) {
                if (!(element instanceof TypeElement typeElement)) {
                    continue;
                }

                // Lecture des paramètres de l'annotation Component
                Map<String, String> annotationValues = getAnnotationValues(typeElement, annotation);
                String name = annotationValues.getOrDefault("name", typeElement.getSimpleName().toString());
                String contextPath = annotationValues.getOrDefault("contextPath", "/application/beans");

                // Parcours des champs injectables dans toute la hiérarchie
                List<CodeBlock> injectionStatements = new ArrayList<>();
                collectInjectableFields(typeElement, injectionStatements);

                // Génération de start()
                MethodSpec.Builder startBuilder = MethodSpec.methodBuilder("start")
                        .addModifiers(Modifier.PUBLIC)
                        .addStatement("$T context = $T.getContext()", Context.class, ContextHolder.class);

                injectionStatements.forEach(startBuilder::addCode);

                // Après les injections, tenter d'appeler onStart() s'il existe
                startBuilder.addCode("try {\n");
                startBuilder.addCode("    java.lang.reflect.Method m = this.getClass().getMethod(\"onStart\");\n");
                startBuilder.addCode("    if (m != null) { m.invoke(this); }\n");
                startBuilder.addCode("} catch (NoSuchMethodException ignored) { } catch (Exception e) { e.printStackTrace(); }\n");

                MethodSpec startMethod = startBuilder.build();

                // Génération de stop()
                MethodSpec stopMethod = MethodSpec.methodBuilder("stop")
                        .addModifiers(Modifier.PUBLIC)
                        .build();

                // Superclass importé correctement
                ClassName superClass = ClassName.get(
                        processingEnv.getElementUtils().getPackageOf(typeElement).getQualifiedName().toString(),
                        typeElement.getSimpleName().toString()
                );

                // Interface Startable de PicoContainer
                ClassName startableInterface = ClassName.get("org.picocontainer", "Startable");

                MethodSpec defaultConstructor = MethodSpec.constructorBuilder()
                        .addModifiers(Modifier.PUBLIC)
                        .build();

                // Création de la classe _Component
                TypeSpec componentClass = TypeSpec.classBuilder(typeElement.getSimpleName() + "_Component")
                        .addModifiers(Modifier.PUBLIC)
                        .superclass(superClass)
                        .addSuperinterface(startableInterface)
                        .addMethod(startMethod)
                        .addMethod(stopMethod)
                        .addMethod(defaultConstructor)
                        .build();

                // Écriture du fichier Java
                String packageName = processingEnv.getElementUtils()
                        .getPackageOf(typeElement).getQualifiedName().toString();
                JavaFile javaFile = JavaFile.builder(packageName, componentClass).build();

                try {
                    JavaFileObject fileObject = processingEnv.getFiler()
                            .createSourceFile(packageName + "." + componentClass.name);
                    try (PrintWriter out = new PrintWriter(fileObject.openWriter())) {
                        javaFile.writeTo(out);
                    }
                } catch (IOException e) {
                    throw new RuntimeException("Erreur génération du composant " + name, e);
                }
            }
        }

        return false;
    }

    private void collectInjectableFields(TypeElement typeElement, List<CodeBlock> injectionStatements) {
        // Parcourir les champs de la classe actuelle
        for (Element field : typeElement.getEnclosedElements()) {
            if (field.getKind() != ElementKind.FIELD) {
                continue;
            }
            Set<Modifier> mods = field.getModifiers();
            if (!mods.contains(Modifier.FINAL) && (mods.contains(Modifier.PROTECTED))) {

                String fieldName = field.getSimpleName().toString();
                String fullType = field.asType().toString();

                int lastDot = fullType.lastIndexOf('.');
                if (lastDot == -1) {
                    continue;
                } // Type primitif ou pas de package

                String packageName = fullType.substring(0, lastDot);
                String simpleName = fullType.substring(lastDot + 1);

                ClassName className = ClassName.get(packageName, simpleName);

                // Déterminer le chemin de lookup en fonction du type
                String lookupPath = determineLookupPath(simpleName, fullType);

                injectionStatements.add(CodeBlock.builder()
                        .addStatement("this.$L = ($T) context.lookup($S)",
                                fieldName, className, lookupPath)
                        .build());
            }
        }

        // Remonter à la classe parente si elle existe et n'est pas Object
        javax.lang.model.type.TypeMirror superclass = typeElement.getSuperclass();
        if (superclass.getKind() == javax.lang.model.type.TypeKind.DECLARED) {
            Element superElement = processingEnv.getTypeUtils().asElement(superclass);
            if (superElement instanceof TypeElement superTypeElement) {
                String superName = superTypeElement.getQualifiedName().toString();
                // Ne pas remonter au-delà de Object ou des classes du JDK
                if (!superName.equals("java.lang.Object") && !superName.startsWith("java.")) {
                    collectInjectableFields(superTypeElement, injectionStatements);
                }
            }
        }
    }

    private Map<String, String> getAnnotationValues(TypeElement typeElement, TypeElement annotation) {
        Map<String, String> map = new HashMap<>();
        for (AnnotationMirror mirror : typeElement.getAnnotationMirrors()) {
            if (!mirror.getAnnotationType().asElement().equals(annotation)) {
                continue;
            }
            for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry : mirror.getElementValues().entrySet()) {
                map.put(entry.getKey().getSimpleName().toString(), entry.getValue().getValue().toString());
            }
        }
        return map;
    }

    private String determineLookupPath(String simpleName, String fullType) {
        // EntityManager est dans /application/persistence/
        if (simpleName.equals("EntityManager")) {
            return "/application/persistence/EntityManager";
        }

        // Les classes qui finissent par "Manager" (PersistenceManager, TransactionManager)
        if (simpleName.endsWith("Manager") && !simpleName.equals("EntityManager")) {
            return "/application/beans/" + simpleName;
        }

        // Les Repository, Model, Menu
        if (simpleName.endsWith("Repository") || simpleName.endsWith("Model") || simpleName.equals("Menu")) {
            return "/application/beans/" + simpleName;
        }

        // Les Service
        if (simpleName.endsWith("Service")) {
            return "/application/beans/" + simpleName;
        }

        // Par défaut
        return "/application/beans/" + simpleName;
    }
}
