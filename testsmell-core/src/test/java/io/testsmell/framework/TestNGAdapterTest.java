package io.testsmell.framework;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TestNGAdapterTest {

    private final TestNGAdapter adapter = new TestNGAdapter();

    @Test
    void shouldIdentifyTestMethodWithoutPublicModifier() {
        MethodDeclaration method = methodWithAnnotation("org.testng.annotations.Test");

        assertThat(adapter.isTestMethod(method)).isTrue();
    }

    @Test
    void shouldIdentifyLifecycleMethods() {
        MethodDeclaration setup = methodWithAnnotation("BeforeMethod");
        MethodDeclaration teardown = methodWithAnnotation("AfterMethod");
        MethodDeclaration classSetup = methodWithAnnotation("BeforeClass");
        MethodDeclaration classTeardown = methodWithAnnotation("AfterClass");

        assertThat(adapter.isSetupMethod(setup)).isTrue();
        assertThat(adapter.isTeardownMethod(teardown)).isTrue();
        assertThat(adapter.isClassSetup(classSetup)).isTrue();
        assertThat(adapter.isClassTeardown(classTeardown)).isTrue();
    }

    @Test
    void shouldTreatEnabledFalseAsIgnored() {
        MethodDeclaration disabledTest = methodWithEnabledFlag(false);

        assertThat(adapter.isIgnoredMethod(disabledTest)).isTrue();
    }

    @Test
    void shouldNotTreatEnabledTrueAsIgnored() {
        MethodDeclaration enabledTest = methodWithEnabledFlag(true);

        assertThat(adapter.isIgnoredMethod(enabledTest)).isFalse();
    }

    @Test
    void shouldExposeFrameworkAndAssertionClassNames() {
        assertThat(adapter.getFramework()).isEqualTo(TestFramework.TESTNG);
        assertThat(adapter.getAssertionClassNames()).containsExactly("org.testng.Assert");
    }

    private static MethodDeclaration methodWithAnnotation(String annotationName) {
        MethodDeclaration methodDeclaration = new MethodDeclaration();
        methodDeclaration.setType("void");
        methodDeclaration.setName("sample");
        methodDeclaration.addAnnotation(annotationName);
        return methodDeclaration;
    }

    private static MethodDeclaration methodWithEnabledFlag(boolean enabled) {
        MethodDeclaration methodDeclaration = new MethodDeclaration();
        methodDeclaration.setType("void");
        methodDeclaration.setName("sample");

        NormalAnnotationExpr annotationExpr = new NormalAnnotationExpr();
        annotationExpr.setName("org.testng.annotations.Test");
        annotationExpr.addPair("enabled", new BooleanLiteralExpr(enabled));

        methodDeclaration.addAnnotation(annotationExpr);
        return methodDeclaration;
    }
}
