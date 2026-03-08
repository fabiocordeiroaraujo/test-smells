package io.testsmell.framework;

import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.MethodDeclaration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JUnit4AdapterTest {

    private final JUnit4Adapter adapter = new JUnit4Adapter();

    @Test
    void shouldIdentifyPublicTestMethod() {
        MethodDeclaration method = methodWithAnnotation("org.junit.Test", true);

        assertThat(adapter.isTestMethod(method)).isTrue();
    }

    @Test
    void shouldRejectNonPublicTestMethod() {
        MethodDeclaration method = methodWithAnnotation("Test", false);

        assertThat(adapter.isTestMethod(method)).isFalse();
    }

    @Test
    void shouldIdentifySetupAndTeardownMethods() {
        MethodDeclaration setup = methodWithAnnotation("Before", true);
        MethodDeclaration teardown = methodWithAnnotation("After", true);

        assertThat(adapter.isSetupMethod(setup)).isTrue();
        assertThat(adapter.isTeardownMethod(teardown)).isTrue();
    }

    @Test
    void shouldIdentifyClassSetupAndClassTeardownMethods() {
        MethodDeclaration classSetup = methodWithAnnotation("BeforeClass", true);
        MethodDeclaration classTeardown = methodWithAnnotation("AfterClass", true);

        assertThat(adapter.isClassSetup(classSetup)).isTrue();
        assertThat(adapter.isClassTeardown(classTeardown)).isTrue();
    }

    @Test
    void shouldIdentifyIgnoredMethodWhenPublic() {
        MethodDeclaration ignoredMethod = methodWithAnnotation("Ignore", true);
        MethodDeclaration nonPublicIgnoredMethod = methodWithAnnotation("Ignore", false);

        assertThat(adapter.isIgnoredMethod(ignoredMethod)).isTrue();
        assertThat(adapter.isIgnoredMethod(nonPublicIgnoredMethod)).isFalse();
    }

    @Test
    void shouldExposeFrameworkAndAssertionClassNames() {
        assertThat(adapter.getFramework()).isEqualTo(TestFramework.JUNIT4);
        assertThat(adapter.getAssertionClassNames()).containsExactly("org.junit.Assert");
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
