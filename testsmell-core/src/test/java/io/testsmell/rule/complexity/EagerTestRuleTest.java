package io.testsmell.rule.complexity;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellDetail;
import io.testsmell.threshold.DefaultThresholds;
import io.testsmell.threshold.SpadiniThresholds;
import io.testsmell.threshold.ThresholdStrategy;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Optional;

import static io.testsmell.rule.RuleTestSupport.methodByName;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class EagerTestRuleTest {

    private final EagerTestRule rule = new EagerTestRule();

    @Test
    void shouldFallbackGracefullyWhenProductionFileIsMissing() throws IOException {
        CompilationUnit testFixture = parseFixture("junit4/EagerTest_smelly.java");
        MethodDeclaration method = methodByName(testFixture, "fourDistinctProductionCalls");
        AnalysisContext context = new AnalysisContext(new DefaultThresholds(), testFixture, "test-project");

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForSingleProductionMethodCall() throws IOException {
        CompilationUnit testFixture = parseFixture("junit4/EagerTest_smelly.java");
        CompilationUnit productionFixture = parseFixture("junit4/EagerTest_Production.java");
        MethodDeclaration method = methodByName(testFixture, "oneProductionCall");

        SmellDetail detail = detail(method, contextWithProduction(testFixture, productionFixture, new DefaultThresholds()));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectTwoDistinctProductionMethodCallsWithDefaultThreshold() throws IOException {
        CompilationUnit testFixture = parseFixture("junit5/EagerTest_smelly.java");
        CompilationUnit productionFixture = parseFixture("junit5/EagerTest_Production.java");
        MethodDeclaration method = methodByName(testFixture, "twoDistinctProductionCalls");

        SmellDetail detail = detail(method, contextWithProduction(testFixture, productionFixture, new DefaultThresholds()));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(2);
        assertThat(detail.locations()).hasSize(2);
    }

    @Test
    void shouldDetectFourDistinctProductionMethodCallsWithDefaultThreshold() throws IOException {
        CompilationUnit testFixture = parseFixture("junit4/EagerTest_smelly.java");
        CompilationUnit productionFixture = parseFixture("junit4/EagerTest_Production.java");
        MethodDeclaration method = methodByName(testFixture, "fourDistinctProductionCalls");

        SmellDetail detail = detail(method, contextWithProduction(testFixture, productionFixture, new DefaultThresholds()));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(4);
        assertThat(detail.locations()).hasSize(4);
    }

    @Test
    void shouldReturnNoneForFourCallsWithSpadiniThreshold() throws IOException {
        CompilationUnit testFixture = parseFixture("junit5/EagerTest_smelly.java");
        CompilationUnit productionFixture = parseFixture("junit5/EagerTest_Production.java");
        MethodDeclaration method = methodByName(testFixture, "fourDistinctProductionCalls");

        SmellDetail detail = detail(method, contextWithProduction(testFixture, productionFixture, new SpadiniThresholds()));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldCountDistinctMethodsOnly() throws IOException {
        CompilationUnit testFixture = parseFixture("junit4/EagerTest_smelly.java");
        CompilationUnit productionFixture = parseFixture("junit4/EagerTest_Production.java");
        MethodDeclaration method = methodByName(testFixture, "repeatedSameProductionCall");

        SmellDetail detail = detail(method, contextWithProduction(testFixture, productionFixture, new DefaultThresholds()));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForCleanFixture() throws IOException {
        CompilationUnit testFixture = parseFixture("junit5/EagerTest_clean.java");
        CompilationUnit productionFixture = parseFixture("junit5/EagerTest_Production.java");
        MethodDeclaration method = methodByName(testFixture, "singleProductionMethod");

        SmellDetail detail = detail(method, contextWithProduction(testFixture, productionFixture, new DefaultThresholds()));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(MethodDeclaration method, AnalysisContext context) {
        return rule.analyze(method, context).get(rule.getName());
    }

    private static AnalysisContext contextWithProduction(
            CompilationUnit testFixture,
            CompilationUnit productionFixture,
            ThresholdStrategy thresholdStrategy
    ) {
        return new AnalysisContext(thresholdStrategy, testFixture, Optional.of(productionFixture), "test-project");
    }
}
