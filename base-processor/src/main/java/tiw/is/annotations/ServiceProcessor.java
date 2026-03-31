package tiw.is.annotations;

import com.squareup.javapoet.*;
import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.tools.JavaFileObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;

@SupportedAnnotationTypes("tiw.is.annotations.service")
@SupportedSourceVersion(SourceVersion.RELEASE_21)
public class ServiceProcessor extends AbstractProcessor {

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(tiw.is.annotations.service.class)) {
            if (!(element instanceof TypeElement classElement)) {
                continue;
            }
            generateServiceSubclass(classElement);
        }
        return false;
    }

    private void generateServiceSubclass(TypeElement classElement) {
        String className = classElement.getSimpleName() + "_Service";
        String packageName = processingEnv.getElementUtils()
                .getPackageOf(classElement)
                .getQualifiedName()
                .toString();

        // Superclass
        ClassName superClass = ClassName.get(packageName, classElement.getSimpleName().toString());

        // Annotation Component importée
        ClassName componentAnnotation = ClassName.get("tiw.is.annotations", "Component");

        // Lire les valeurs de l'annotation @service
        service serviceAnnotation = classElement.getAnnotation(service.class);
        String name = serviceAnnotation.name();

        // Si name est vide, utiliser le nom de la classe
        if (name == null || name.isEmpty()) {
            name = classElement.getSimpleName().toString();
        }

        // Collecter les méthodes @MustBeInTransaction
//        List<ExecutableElement> transactionalMethods = new ArrayList<>();
//        collectMustBeInTransactionMethods(classElement, transactionalMethods);

        // Log pour debug
//        processingEnv.getMessager().printMessage(
//            javax.tools.Diagnostic.Kind.NOTE,
//            "ServiceProcessor: " + classElement.getSimpleName() + " a " + transactionalMethods.size() + " méthodes @MustBeInTransaction"
//        );

        // Si des méthodes @MustBeInTransaction existent, ajouter un champ TransactionManager
//        boolean hasMustBeInTransaction = !transactionalMethods.isEmpty();

        TypeSpec.Builder classBuilder = TypeSpec.classBuilder(className)
                .addModifiers(Modifier.PUBLIC)
                .superclass(superClass)
                .addAnnotation(componentAnnotation);

        // Ajouter TransactionManager si nécessaire
//        if (hasMustBeInTransaction) {
//            ClassName tmType = ClassName.get("tiw.is.pizza.utils", "TransactionManager");
//            FieldSpec tmField = FieldSpec.builder(tmType, "transactionManager", Modifier.PROTECTED)
//                    .build();
//            classBuilder.addField(tmField);
//        }

        // Générer getter pour name
        MethodSpec getNameMethod = MethodSpec.methodBuilder("getName")
                .addModifiers(Modifier.PUBLIC)
                .returns(String.class)
                .addStatement("return $S", name)
                .build();
        classBuilder.addMethod(getNameMethod);

        // Générer les méthodes avec vérification de transaction
//        for (ExecutableElement method : transactionalMethods) {
//            MethodSpec checkedMethod = generateMethodWithTransactionCheck(method);
//            classBuilder.addMethod(checkedMethod);
//        }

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

//    private void collectMustBeInTransactionMethods(TypeElement typeElement, List<ExecutableElement> transactionalMethods) {
//        for (Element enclosed : typeElement.getEnclosedElements()) {
//            if (enclosed.getKind() == ElementKind.METHOD) {
//                ExecutableElement method = (ExecutableElement) enclosed;
//                if (method.getAnnotation(MustBeInTransaction.class) != null) {
//                    transactionalMethods.add(method);
//                }
//            }
//        }
//
//        // Remonter à la classe parente si elle existe
//        javax.lang.model.type.TypeMirror superclass = typeElement.getSuperclass();
//        if (superclass.getKind() == javax.lang.model.type.TypeKind.DECLARED) {
//            Element superElement = processingEnv.getTypeUtils().asElement(superclass);
//            if (superElement instanceof TypeElement superTypeElement) {
//                String superName = superTypeElement.getQualifiedName().toString();
//                if (!superName.equals("java.lang.Object") && !superName.startsWith("java.")) {
//                    collectMustBeInTransactionMethods(superTypeElement, transactionalMethods);
//                }
//            }
//        }
//    }
//
//    private MethodSpec generateMethodWithTransactionCheck(ExecutableElement method) {
//        String methodName = method.getSimpleName().toString();
//        TypeMirror returnType = method.getReturnType();
//
//        MethodSpec.Builder methodBuilder = MethodSpec.methodBuilder(methodName)
//                .addModifiers(Modifier.PUBLIC)
//                .addAnnotation(Override.class)
//                .returns(TypeName.get(returnType));
//
//        // Copier les paramètres
//        List<String> paramNames = new ArrayList<>();
//        for (VariableElement param : method.getParameters()) {
//            String paramName = param.getSimpleName().toString();
//            paramNames.add(paramName);
//            methodBuilder.addParameter(TypeName.get(param.asType()), paramName);
//        }
//
//        // Copier les exceptions
//        for (TypeMirror thrownType : method.getThrownTypes()) {
//            methodBuilder.addException(TypeName.get(thrownType));
//        }
//
//        // Générer le code de vérification de transaction
//        String superCall = "super." + methodName + "(" + String.join(", ", paramNames) + ")";
//
//        boolean isVoid = returnType.toString().equals("void");
//
//        ClassName exceptionType = ClassName.get("tiw.is.pizza.exceptions", "MustBeInTransactionException");
//
//        methodBuilder
//            .beginControlFlow("if (!transactionManager.isTransactionActive())")
//            .addStatement("throw new $T()", exceptionType)
//            .endControlFlow();
//
//        if (isVoid) {
//            methodBuilder.addStatement(superCall);
//        } else {
//            methodBuilder.addStatement("return " + superCall);
//        }
//
//        return methodBuilder.build();
//    }
}
