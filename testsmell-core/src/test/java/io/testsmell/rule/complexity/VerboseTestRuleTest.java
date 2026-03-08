package io.testsmell.rule.complexity;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellDetail;
import io.testsmell.threshold.SpadiniThresholds;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static io.testsmell.rule.RuleTestSupport.context;
import static io.testsmell.rule.RuleTestSupport.defaultContext;
import static io.testsmell.rule.RuleTestSupport.methodByName;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class VerboseTestRuleTest {

    private final VerboseTestRule rule = new VerboseTestRule();

    @Test
    void shouldDetectSingleStatementWithDefaultThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/VerboseTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "oneStatement");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
    }

    @Test
    void shouldDetectFiveStatementsWithDefaultThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/VerboseTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "fiveStatements");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(5);
    }

    @Test
    void shouldReturnNoneForThirteenStatementsWithSpadiniThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/VerboseTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "thirteenStatements");
        AnalysisContext context = context(fixture, new SpadiniThresholds());

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectTwentyStatementsWithSpadiniThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/VerboseTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "twentyStatements");
        AnalysisContext context = context(fixture, new SpadiniThresholds());

        SmellDetail detail = detail(method, context);

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(20);
    }

    @Test
    void shouldProvideMethodRangeLocationsWhenDetected() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/VerboseTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "twentyStatements");
        AnalysisContext context = context(fixture, new SpadiniThresholds());

        SmellDetail detail = detail(method, context);

        assertThat(detail.locations()).isNotEmpty();
        assertThat(detail.locations().get(0).line()).isGreaterThan(0);
        assertThat(detail.locations().get(0).snippet()).contains("twentyStatements");
    }

    @Test
    void shouldReturnNoneForCleanFixtureWithSpadiniThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/VerboseTest_clean.java");
        MethodDeclaration method = methodByName(fixture, "fiveStatements");
        AnalysisContext context = context(fixture, new SpadiniThresholds());

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldRespectCustomThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/VerboseTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "fiveStatements");
        AnalysisContext context = context(fixture, smellName -> 5);

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(MethodDeclaration method, AnalysisContext context) {
        return rule.analyze(method, context).get(rule.getName());
    }
}
