package io.testsmell.framework;

import com.github.javaparser.ast.body.MethodDeclaration;

import java.util.Set;

public final class JUnit4Adapter implements TestFrameworkAdapter {

    private static final Set<String> TEST_ANNOTATIONS = Set.of("org.junit.Test", "Test");
    private static final Set<String> SETUP_ANNOTATIONS = Set.of("org.junit.Before", "Before");
    private static final Set<String> TEARDOWN_ANNOTATIONS = Set.of("org.junit.After", "After");
    private static final Set<String> CLASS_SETUP_ANNOTATIONS = Set.of("org.junit.BeforeClass", "BeforeClass");
    private static final Set<String> CLASS_TEARDOWN_ANNOTATIONS = Set.of("org.junit.AfterClass", "AfterClass");
    private static final Set<String> IGNORED_ANNOTATIONS = Set.of("org.junit.Ignore", "Ignore");
    private static final Set<String> ASSERTION_CLASS_NAMES = Set.of("org.junit.Assert");

    @Override
    public boolean isTestMethod(MethodDeclaration methodDeclaration) {
        return isPublicAnnotatedMethod(methodDeclaration, TEST_ANNOTATIONS);
    }

    @Override
    public boolean isSetupMethod(MethodDeclaration methodDeclaration) {
        return isPublicAnnotatedMethod(methodDeclaration, SETUP_ANNOTATIONS);
    }

    @Override
    public boolean isTeardownMethod(MethodDeclaration methodDeclaration) {
        return isPublicAnnotatedMethod(methodDeclaration, TEARDOWN_ANNOTATIONS);
    }

    @Override
    public boolean isIgnoredMethod(MethodDeclaration methodDeclaration) {
        return isPublicAnnotatedMethod(methodDeclaration, IGNORED_ANNOTATIONS);
    }

    @Override
    public boolean isClassSetup(MethodDeclaration methodDeclaration) {
        return isPublicAnnotatedMethod(methodDeclaration, CLASS_SETUP_ANNOTATIONS);
    }

    @Override
    public boolean isClassTeardown(MethodDeclaration methodDeclaration) {
        return isPublicAnnotatedMethod(methodDeclaration, CLASS_TEARDOWN_ANNOTATIONS);
    }

    @Override
    public Set<String> getAssertionClassNames() {
        return ASSERTION_CLASS_NAMES;
    }

    @Override
    public TestFramework getFramework() {
        return TestFramework.JUNIT4;
    }

    private static boolean isPublicAnnotatedMethod(MethodDeclaration methodDeclaration, Set<String> annotationNames) {
        return methodDeclaration != null
                && methodDeclaration.isPublic()
                && hasAnyAnnotation(methodDeclaration, annotationNames);
    }

    private static boolean hasAnyAnnotation(MethodDeclaration methodDeclaration, Set<String> annotationNames) {
        return methodDeclaration.getAnnotations().stream()
                .map(annotation -> annotation.getNameAsString())
                .anyMatch(annotationName -> annotationNames.contains(annotationName)
                        || annotationNames.contains(toSimpleName(annotationName)));
    }

    private static String toSimpleName(String annotationName) {
        int separator = annotationName.lastIndexOf('.');
        return separator < 0 ? annotationName : annotationName.substring(separator + 1);
    }
}
