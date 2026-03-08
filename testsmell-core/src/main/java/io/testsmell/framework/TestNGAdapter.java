package io.testsmell.framework;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;

import java.util.Set;

public final class TestNGAdapter implements TestFrameworkAdapter {

    private static final Set<String> TEST_ANNOTATIONS = Set.of("org.testng.annotations.Test", "Test");
    private static final Set<String> SETUP_ANNOTATIONS = Set.of("org.testng.annotations.BeforeMethod", "BeforeMethod");
    private static final Set<String> TEARDOWN_ANNOTATIONS = Set.of("org.testng.annotations.AfterMethod", "AfterMethod");
    private static final Set<String> CLASS_SETUP_ANNOTATIONS = Set.of("org.testng.annotations.BeforeClass", "BeforeClass");
    private static final Set<String> CLASS_TEARDOWN_ANNOTATIONS = Set.of("org.testng.annotations.AfterClass", "AfterClass");
    private static final Set<String> ASSERTION_CLASS_NAMES = Set.of("org.testng.Assert");

    @Override
    public boolean isTestMethod(MethodDeclaration methodDeclaration) {
        return methodDeclaration != null && hasAnyAnnotation(methodDeclaration, TEST_ANNOTATIONS);
    }

    @Override
    public boolean isSetupMethod(MethodDeclaration methodDeclaration) {
        return methodDeclaration != null && hasAnyAnnotation(methodDeclaration, SETUP_ANNOTATIONS);
    }

    @Override
    public boolean isTeardownMethod(MethodDeclaration methodDeclaration) {
        return methodDeclaration != null && hasAnyAnnotation(methodDeclaration, TEARDOWN_ANNOTATIONS);
    }

    @Override
    public boolean isIgnoredMethod(MethodDeclaration methodDeclaration) {
        if (methodDeclaration == null) {
            return false;
        }

        return methodDeclaration.getAnnotations().stream()
                .filter(TestNGAdapter::isTestAnnotation)
                .filter(NormalAnnotationExpr.class::isInstance)
                .map(NormalAnnotationExpr.class::cast)
                .flatMap(annotation -> annotation.getPairs().stream())
                .filter(pair -> "enabled".equals(pair.getNameAsString()))
                .map(pair -> pair.getValue())
                .anyMatch(TestNGAdapter::isFalseLiteral);
    }

    @Override
    public boolean isClassSetup(MethodDeclaration methodDeclaration) {
        return methodDeclaration != null && hasAnyAnnotation(methodDeclaration, CLASS_SETUP_ANNOTATIONS);
    }

    @Override
    public boolean isClassTeardown(MethodDeclaration methodDeclaration) {
        return methodDeclaration != null && hasAnyAnnotation(methodDeclaration, CLASS_TEARDOWN_ANNOTATIONS);
    }

    @Override
    public Set<String> getAssertionClassNames() {
        return ASSERTION_CLASS_NAMES;
    }

    @Override
    public TestFramework getFramework() {
        return TestFramework.TESTNG;
    }

    private static boolean hasAnyAnnotation(MethodDeclaration methodDeclaration, Set<String> annotationNames) {
        return methodDeclaration.getAnnotations().stream()
                .map(annotation -> annotation.getNameAsString())
                .anyMatch(annotationName -> annotationNames.contains(annotationName)
                        || annotationNames.contains(toSimpleName(annotationName)));
    }

    private static boolean isTestAnnotation(AnnotationExpr annotationExpr) {
        String annotationName = annotationExpr.getNameAsString();
        return TEST_ANNOTATIONS.contains(annotationName) || TEST_ANNOTATIONS.contains(toSimpleName(annotationName));
    }

    private static boolean isFalseLiteral(Expression expression) {
        if (expression.isBooleanLiteralExpr()) {
            return !expression.asBooleanLiteralExpr().getValue();
        }
        return "false".equalsIgnoreCase(expression.toString().trim());
    }

    private static String toSimpleName(String annotationName) {
        int separator = annotationName.lastIndexOf('.');
        return separator < 0 ? annotationName : annotationName.substring(separator + 1);
    }
}
