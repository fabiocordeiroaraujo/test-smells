package io.testsmell.rule;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.threshold.ThresholdStrategy;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AbstractSmellRuleTest {

    @Test
    void shouldDetectTestMethodFromAnnotation() {
        TestableRule rule = new TestableRule();
        MethodDeclaration method = new MethodDeclaration();
        method.addAnnotation("org.junit.jupiter.api.Test");

        assertThat(rule.isTest(method)).isTrue();
        assertThat(rule.testAnnotation(method)).contains("Test");
    }

    @Test
    void shouldNotDetectMethodWithoutTestAnnotation() {
        TestableRule rule = new TestableRule();
        MethodDeclaration method = new MethodDeclaration();
        method.addAnnotation("BeforeEach");

        assertThat(rule.isTest(method)).isFalse();
        assertThat(rule.testAnnotation(method)).isEmpty();
    }

    @Test
    void shouldCreateNoneDetailForZeroCount() {
        TestableRule rule = new TestableRule();

        SmellDetail detail = rule.detailFor(0);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReadThresholdFromContext() {
        TestableRule rule = new TestableRule();
        ThresholdStrategy strategy = smellName -> 7;
        AnalysisContext context = new AnalysisContext(strategy, new CompilationUnit(), "sample");

        assertThat(rule.currentThreshold(context)).isEqualTo(7);
    }

    @Test
    void shouldReturnZeroThresholdWhenContextIsNull() {
        TestableRule rule = new TestableRule();

        assertThat(rule.currentThreshold(null)).isZero();
    }

    private static final class TestableRule extends AbstractSmellRule {

        @Override
        public String getName() {
            return "TestableRule";
        }

        @Override
        public SmellCategory getCategory() {
            return SmellCategory.SEMANTIC;
        }

        @Override
        public boolean isMethodLevel() {
            return true;
        }

        private boolean isTest(MethodDeclaration method) {
            return isTestMethod(method);
        }

        private Optional<String> testAnnotation(MethodDeclaration method) {
            return getTestAnnotation(method);
        }

        private SmellDetail detailFor(int count) {
            return createDetail(count);
        }

        private int currentThreshold(AnalysisContext context) {
            return threshold(context);
        }
    }
}
