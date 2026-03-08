package io.testsmell.rule.complexity;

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

class ExceptionHandlingRuleTest {

    private final ExceptionHandlingRule rule = new ExceptionHandlingRule();

    @Test
    void shouldDetectTryCatchInsideTestMethod() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/ExceptionHandling_smelly.java");
        MethodDeclaration method = methodByName(fixture, "tryCatchInsideTest");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("try");
    }

    @Test
    void shouldDetectThrowsClauseInTestMethod() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/ExceptionHandling_smelly.java");
        MethodDeclaration method = methodByName(fixture, "throwsClauseTest");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("throws");
    }

    @Test
    void shouldNotDetectWhenMethodUsesAssertThrows() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/ExceptionHandling_smelly.java");
        MethodDeclaration method = methodByName(fixture, "assertThrowsAlternative");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldNotDetectWhenMethodUsesJUnit4ExpectedAnnotation() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/ExceptionHandling_smelly.java");
        MethodDeclaration method = methodByName(fixture, "expectedExceptionAnnotation");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectTryCatchAndThrowsCombination() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/ExceptionHandling_smelly.java");
        MethodDeclaration method = methodByName(fixture, "combinationTryCatchAndThrows");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(2);
    }

    @Test
    void shouldRespectConfiguredThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/ExceptionHandling_smelly.java");
        MethodDeclaration method = methodByName(fixture, "combinationTryCatchAndThrows");
        AnalysisContext context = context(fixture, smellName -> 2);

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForCleanFixture() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/ExceptionHandling_clean.java");
        MethodDeclaration method = methodByName(fixture, "assertThrowsAlternative");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(MethodDeclaration method, AnalysisContext context) {
        return rule.analyze(method, context).get(rule.getName());
    }
}
