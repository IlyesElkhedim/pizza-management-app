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

@SupportedAnnotationTypes("tiw.is.annotations.controller")
@SupportedSourceVersion(SourceVersion.RELEASE_21)
public class ControllerProcessor extends AbstractProcessor {

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(tiw.is.annotations.controller.class)) {
            if (!(element instanceof TypeElement classElement)) {
                continue;
            }
            generateControllerSubclass(classElement);
        }
        return false;
    }

    private void generateControllerSubclass(TypeElement classElement) {
        String className = classElement.getSimpleName() + "_Controller";
        String packageName = processingEnv.getElementUtils()
                .getPackageOf(classElement)
                .getQualifiedName()
                .toString();

        // Superclass importé correctement
        ClassName superClass = ClassName.get(packageName, classElement.getSimpleName().toString());

        // Annotation Component importée
        ClassName componentAnnotation = ClassName.get("tiw.is.annotations", "Component");

        // Lire les valeurs de l'annotation @controller
        controller controllerAnnotation = classElement.getAnnotation(controller.class);
        String name = controllerAnnotation.name();
        String contextPath = controllerAnnotation.contextPath();

        // Si name est vide, utiliser le nom de la classe
        if (name == null || name.isEmpty()) {
            name = classElement.getSimpleName().toString();
        }

        // Collecter les méthodes @DoPost
        List<ExecutableElement> doPostMethods = new ArrayList<>();
        collectDoPostMethods(classElement, doPostMethods);

        // Log pour debug
        processingEnv.getMessager().printMessage(
            javax.tools.Diagnostic.Kind.NOTE,
            "ControllerProcessor: " + classElement.getSimpleName() + " a " + doPostMethods.size() + " méthodes @DoPost"
        );

        // Si des méthodes @DoPost existent, ajouter un champ TransactionManager
        boolean hasDoPost = !doPostMethods.isEmpty();

        TypeSpec.Builder classBuilder = TypeSpec.classBuilder(className)
                .addModifiers(Modifier.PUBLIC)
                .superclass(superClass)
                .addAnnotation(componentAnnotation);

        // Ajouter TransactionManager si nécessaire
        if (hasDoPost) {
            ClassName tmType = ClassName.get("tiw.is.pizza.utils", "TransactionManager");
            FieldSpec tmField = FieldSpec.builder(tmType, "transactionManager", Modifier.PROTECTED)
                    .build();
            classBuilder.addField(tmField);
        }

        // Générer getter pour name
        MethodSpec getNameMethod = MethodSpec.methodBuilder("getName")
                .addModifiers(Modifier.PUBLIC)
                .returns(String.class)
                .addStatement("return $S", name)
                .build();
        classBuilder.addMethod(getNameMethod);

        // Générer getter pour contextPath si présent
        if (contextPath != null && !contextPath.isEmpty()) {
            MethodSpec getContextPathMethod = MethodSpec.methodBuilder("getContextPath")
                    .addModifiers(Modifier.PUBLIC)
                    .returns(String.class)
                    .addStatement("return $S", contextPath)
                    .build();
            classBuilder.addMethod(getContextPathMethod);
        }

        // Générer les méthodes transactionnelles
        for (ExecutableElement method : doPostMethods) {
            MethodSpec transactionalMethod = generateTransactionalMethod(method);
            classBuilder.addMethod(transactionalMethod);
        }

        TypeSpec subclass = classBuilder.build();

        // Écriture du fichier Java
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
            throw new RuntimeException("Erreur génération de " + className, e);
        }
    }

    private void collectDoPostMethods(TypeElement typeElement, List<ExecutableElement> doPostMethods) {
        for (Element enclosed : typeElement.getEnclosedElements()) {
            if (enclosed.getKind() == ElementKind.METHOD) {
                ExecutableElement method = (ExecutableElement) enclosed;
                if (method.getAnnotation(DoPost.class) != null) {
                    doPostMethods.add(method);
                }
            }
        }

        // Remonter à la classe parente si elle existe
        javax.lang.model.type.TypeMirror superclass = typeElement.getSuperclass();
        if (superclass.getKind() == javax.lang.model.type.TypeKind.DECLARED) {
            Element superElement = processingEnv.getTypeUtils().asElement(superclass);
            if (superElement instanceof TypeElement superTypeElement) {
                String superName = superTypeElement.getQualifiedName().toString();
                if (!superName.equals("java.lang.Object") && !superName.startsWith("java.")) {
                    collectDoPostMethods(superTypeElement, doPostMethods);
                }
            }
        }
    }

    private MethodSpec generateTransactionalMethod(ExecutableElement method) {
        String methodName = method.getSimpleName().toString();
        TypeMirror returnType = method.getReturnType();

        MethodSpec.Builder methodBuilder = MethodSpec.methodBuilder(methodName)
                .addModifiers(Modifier.PUBLIC)
                .addAnnotation(Override.class)
                .returns(TypeName.get(returnType));

        // Copier les paramètres
        List<String> paramNames = new ArrayList<>();
        for (VariableElement param : method.getParameters()) {
            String paramName = param.getSimpleName().toString();
            paramNames.add(paramName);
            methodBuilder.addParameter(TypeName.get(param.asType()), paramName);
        }

        // Copier les exceptions
        for (TypeMirror thrownType : method.getThrownTypes()) {
            methodBuilder.addException(TypeName.get(thrownType));
        }

        // Générer le code de gestion des transactions
        String superCall = "super." + methodName + "(" + String.join(", ", paramNames) + ")";

        boolean isVoid = returnType.toString().equals("void");

        if (isVoid) {
            methodBuilder
                .addStatement("transactionManager.beginTransaction()")
                .beginControlFlow("try")
                .addStatement(superCall)
                .addStatement("transactionManager.commitTransaction()")
                .nextControlFlow("catch ($T e)", Exception.class)
                .addStatement("transactionManager.rollbackTransaction()")
                .addStatement("throw e")
                .endControlFlow();
        } else {
            methodBuilder
                .addStatement("transactionManager.beginTransaction()")
                .beginControlFlow("try")
                .addStatement("$T result = " + superCall, returnType)
                .addStatement("transactionManager.commitTransaction()")
                .addStatement("return result")
                .nextControlFlow("catch ($T e)", Exception.class)
                .addStatement("transactionManager.rollbackTransaction()")
                .addStatement("throw e")
                .endControlFlow();
        }

        return methodBuilder.build();
    }
}
