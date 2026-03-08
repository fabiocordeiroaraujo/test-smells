package io.testsmell.framework;

import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.MethodDeclaration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CompositeTestFrameworkAdapterTest {

    private final CompositeTestFrameworkAdapter adapter =
            new CompositeTestFrameworkAdapter(List.of(new JUnit4Adapter(), new JUnit5Adapter()));

    @Test
    void shouldMatchMethodsFromAnyAdapter() {
        MethodDeclaration junit4Test = methodWithAnnotation("Test", true);
        MethodDeclaration junit5Test = methodWithAnnotation("RepeatedTest", false);
        MethodDeclaration nonTest = methodWithAnnotation("BeforeMethod", false);

        assertThat(adapter.isTestMethod(junit4Test)).isTrue();
        assertThat(adapter.isTestMethod(junit5Test)).isTrue();
        assertThat(adapter.isTestMethod(nonTest)).isFalse();
    }

    @Test
    void shouldMatchLifecycleMethodsFromAnyAdapter() {
        MethodDeclaration setup4 = methodWithAnnotation("Before", true);
        MethodDeclaration setup5 = methodWithAnnotation("BeforeEach", false);
        MethodDeclaration teardown4 = methodWithAnnotation("After", true);
        MethodDeclaration teardown5 = methodWithAnnotation("AfterEach", false);

        assertThat(adapter.isSetupMethod(setup4)).isTrue();
        assertThat(adapter.isSetupMethod(setup5)).isTrue();
        assertThat(adapter.isTeardownMethod(teardown4)).isTrue();
        assertThat(adapter.isTeardownMethod(teardown5)).isTrue();
    }

    @Test
    void shouldMatchIgnoredMethodsFromAnyAdapter() {
        MethodDeclaration ignored4 = methodWithAnnotation("Ignore", true);
        MethodDeclaration disabled5 = methodWithAnnotation("Disabled", false);

        assertThat(adapter.isIgnoredMethod(ignored4)).isTrue();
        assertThat(adapter.isIgnoredMethod(disabled5)).isTrue();
    }

    @Test
    void shouldMergeAssertionClassNamesAndUseUnknownFramework() {
        assertThat(adapter.getAssertionClassNames())
                .containsExactlyInAnyOrder("org.junit.Assert", "org.junit.jupiter.api.Assertions");
        assertThat(adapter.getFramework()).isEqualTo(TestFramework.UNKNOWN);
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
