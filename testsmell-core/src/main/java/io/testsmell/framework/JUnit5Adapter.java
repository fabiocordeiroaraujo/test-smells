package io.testsmell.framework;

import com.github.javaparser.ast.body.MethodDeclaration;

import java.util.Set;

public final class JUnit5Adapter implements TestFrameworkAdapter {

    private static final Set<String> TEST_ANNOTATIONS = Set.of(
            "org.junit.jupiter.api.Test",
            "org.junit.jupiter.params.ParameterizedTest",
            "org.junit.jupiter.api.RepeatedTest",
            "Test",
            "ParameterizedTest",
            "RepeatedTest"
    );
    private static final Set<String> SETUP_ANNOTATIONS = Set.of("org.junit.jupiter.api.BeforeEach", "BeforeEach");
    private static final Set<String> TEARDOWN_ANNOTATIONS = Set.of("org.junit.jupiter.api.AfterEach", "AfterEach");
    private static final Set<String> CLASS_SETUP_ANNOTATIONS = Set.of("org.junit.jupiter.api.BeforeAll", "BeforeAll");
    private static final Set<String> CLASS_TEARDOWN_ANNOTATIONS = Set.of("org.junit.jupiter.api.AfterAll", "AfterAll");
    private static final Set<String> IGNORED_ANNOTATIONS = Set.of("org.junit.jupiter.api.Disabled", "Disabled");
    private static final Set<String> ASSERTION_CLASS_NAMES = Set.of("org.junit.jupiter.api.Assertions");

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
        return methodDeclaration != null && hasAnyAnnotation(methodDeclaration, IGNORED_ANNOTATIONS);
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
        return TestFramework.JUNIT5;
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
