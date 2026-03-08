package io.testsmell.rule.semantic;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellDetail;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static io.testsmell.rule.RuleTestSupport.context;
import static io.testsmell.rule.RuleTestSupport.defaultContext;
import static io.testsmell.rule.RuleTestSupport.methodByName;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class UnknownTestRuleTest {

    private final UnknownTestRule rule = new UnknownTestRule();

    @Test
    void shouldDetectTestMethodWithoutAssertions() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/UnknownTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "noAssertionTest");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations()).hasSize(1);
        assertThat(detail.locations().get(0).snippet()).contains("noAssertionTest");
    }

    @Test
    void shouldReturnNoneWhenMethodHasAssertions() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/UnknownTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "assertionTest");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldTreatFailAsValidAssertion() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/UnknownTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "failOnlyTest");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldTreatAssertThrowsAsValidAssertion() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/UnknownTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "assertThrowsTest");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldTreatAssertThatThrownByEntryAsValidAssertion() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/UnknownTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "assertThatThrownByOnlyTest");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldIgnoreMethodWithoutTestAnnotation() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/UnknownTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "helperMethodWithoutTestAnnotation");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldRespectConfiguredThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/UnknownTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "noAssertionTest");
        AnalysisContext context = context(fixture, smellName -> 1);

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForCleanFixture() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/UnknownTest_clean.java");
        MethodDeclaration method = methodByName(fixture, "hasStandardAssertion");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(MethodDeclaration method, AnalysisContext context) {
        return rule.analyze(method, context).get(rule.getName());
    }
}
