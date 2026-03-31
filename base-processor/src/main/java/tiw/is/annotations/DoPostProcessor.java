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
@SupportedAnnotationTypes("tiw.is.annotations.controller")
public class DoPostProcessor extends AbstractProcessor {

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        // On traite les classes annotées @controller pour trouver les méthodes @DoPost
        for (Element element : roundEnv.getElementsAnnotatedWith(controller.class)) {
            if (!(element instanceof TypeElement classElement)) {
                continue;
            }

            // Vérifier si la classe a des méthodes @DoPost (dans toute la hiérarchie)
            List<ExecutableElement> doPostMethods = new ArrayList<>();
            collectDoPostMethods(classElement, doPostMethods);

            if (!doPostMethods.isEmpty()) {
                generateControllerWithTransactions(classElement, doPostMethods);
            }
        }
        return false;
    }

    private void collectDoPostMethods(TypeElement typeElement, List<ExecutableElement> doPostMethods) {
        // Parcourir les méthodes de la classe actuelle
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

    private void generateControllerWithTransactions(TypeElement classElement, List<ExecutableElement> doPostMethods) {
        String originalClassName = classElement.getSimpleName().toString();
        String newClassName = originalClassName + "_WithTransactions";
        String packageName = processingEnv.getElementUtils()
                .getPackageOf(classElement)
                .getQualifiedName()
                .toString();

        // Classe parente : XxxController_Controller (pas _Component, qui n'existe pas encore)
        ClassName superClass = ClassName.get(packageName, originalClassName + "_Controller");

        // TransactionManager
        ClassName tmType = ClassName.get("tiw.is.pizza.utils", "TransactionManager");

        // Ajouter un champ TransactionManager (protected pour injection)
        FieldSpec tmField = FieldSpec.builder(tmType, "transactionManager", Modifier.PROTECTED)
                .build();

        // Annotation @Component pour que BaseProcessor traite cette classe
        ClassName componentAnnotation = ClassName.get("tiw.is.annotations", "Component");

        TypeSpec.Builder classBuilder = TypeSpec.classBuilder(newClassName)
                .addModifiers(Modifier.PUBLIC)
                .superclass(superClass)
                .addAnnotation(componentAnnotation)
                .addField(tmField);

        // Constructeur vide
        MethodSpec constructor = MethodSpec.constructorBuilder()
                .addModifiers(Modifier.PUBLIC)
                .build();
        classBuilder.addMethod(constructor);


        // Générer les méthodes interceptées
        for (ExecutableElement method : doPostMethods) {
            MethodSpec interceptedMethod = generateTransactionalMethod(method);
            classBuilder.addMethod(interceptedMethod);
        }

        TypeSpec generatedClass = classBuilder.build();

        // Écrire le fichier
        JavaFile javaFile = JavaFile.builder(packageName, generatedClass)
                .indent("    ")
                .build();

        try {
            JavaFileObject fileObject = processingEnv.getFiler()
                    .createSourceFile(packageName + "." + newClassName);
            try (PrintWriter out = new PrintWriter(fileObject.openWriter())) {
                javaFile.writeTo(out);
            }
        } catch (IOException e) {
            processingEnv.getMessager().printMessage(
                javax.tools.Diagnostic.Kind.ERROR,
                "Erreur lors de la génération de " + newClassName + ": " + e.getMessage()
            );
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
