package io.testsmell.framework;

import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.MethodDeclaration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JUnit5AdapterTest {

    private final JUnit5Adapter adapter = new JUnit5Adapter();

    @Test
    void shouldIdentifyPackagePrivateTestMethod() {
        MethodDeclaration method = methodWithAnnotation("org.junit.jupiter.api.Test", false);

        assertThat(adapter.isTestMethod(method)).isTrue();
    }

    @Test
    void shouldIdentifyParameterizedAndRepeatedTests() {
        MethodDeclaration parameterized = methodWithAnnotation("ParameterizedTest", false);
        MethodDeclaration repeated = methodWithAnnotation("org.junit.jupiter.api.RepeatedTest", false);

        assertThat(adapter.isTestMethod(parameterized)).isTrue();
        assertThat(adapter.isTestMethod(repeated)).isTrue();
    }

    @Test
    void shouldIdentifyMethodLifecycleAnnotations() {
        MethodDeclaration setup = methodWithAnnotation("BeforeEach", false);
        MethodDeclaration teardown = methodWithAnnotation("AfterEach", false);

        assertThat(adapter.isSetupMethod(setup)).isTrue();
        assertThat(adapter.isTeardownMethod(teardown)).isTrue();
    }

    @Test
    void shouldIdentifyClassLifecycleAnnotations() {
        MethodDeclaration classSetup = methodWithAnnotation("BeforeAll", false);
        MethodDeclaration classTeardown = methodWithAnnotation("AfterAll", false);

        assertThat(adapter.isClassSetup(classSetup)).isTrue();
        assertThat(adapter.isClassTeardown(classTeardown)).isTrue();
    }

    @Test
    void shouldIdentifyDisabledMethodAsIgnored() {
        MethodDeclaration method = methodWithAnnotation("Disabled", false);

        assertThat(adapter.isIgnoredMethod(method)).isTrue();
    }

    @Test
    void shouldExposeFrameworkAndAssertionClassNames() {
        assertThat(adapter.getFramework()).isEqualTo(TestFramework.JUNIT5);
        assertThat(adapter.getAssertionClassNames()).containsExactly("org.junit.jupiter.api.Assertions");
    }

    private static MethodDeclaration methodWithAnnotation(String annotationName, boolean isPublic) {
        MethodDeclaration methodDeclaration = new MethodDeclaration();
        methodDeclaration.setType("void");
        methodDeclaration.setName("sample");
        if (isPublic) {
            methodDeclaration.addModifier(Modifier.Keyword.PUBLIC);
        }
        methodDeclaration.addAnnotation(annotationName);
        return methodDeclaration;
    }
}
