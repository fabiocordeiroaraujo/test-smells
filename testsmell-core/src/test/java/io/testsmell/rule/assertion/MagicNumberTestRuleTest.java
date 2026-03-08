package io.testsmell.rule.assertion;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellDetail;
import io.testsmell.threshold.ThresholdStrategy;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static io.testsmell.rule.RuleTestSupport.context;
import static io.testsmell.rule.RuleTestSupport.defaultContext;
import static io.testsmell.rule.RuleTestSupport.methodByName;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class MagicNumberTestRuleTest {

    private final MagicNumberTestRule rule = new MagicNumberTestRule();

    @Test
    void shouldDetectIntegerLiteralInAssertion() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/MagicNumber_smelly.java");
        MethodDeclaration method = methodByName(fixture, "intLiteral");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).isEqualTo("42");
    }

    @Test
    void shouldDetectDoubleLiteralsInAssertionArguments() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/MagicNumber_smelly.java");
        MethodDeclaration method = methodByName(fixture, "doubleLiteral");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isGreaterThanOrEqualTo(2);
        assertThat(detail.locations().stream().map(location -> location.snippet()))
                .contains("3.14", "0.001");
    }

    @Test
    void shouldDetectCommonNumbersByDefault() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/MagicNumber_smelly.java");
        MethodDeclaration method = methodByName(fixture, "commonNumbersOnly");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isGreaterThanOrEqualTo(3);
    }

    @Test
    void shouldAllowExcludingCommonNumbersThroughThresholdConfiguration() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/MagicNumber_smelly.java");
        MethodDeclaration method = methodByName(fixture, "commonNumbersOnly");
        ThresholdStrategy strategy = mapBackedThresholds(Map.of(
                normalize("MagicNumberTestExcludeCommonNumbers"), 1
        ));
        AnalysisContext context = context(fixture, strategy);

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldAllowExcludingConfiguredMagicNumbers() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/MagicNumber_smelly.java");
        MethodDeclaration method = methodByName(fixture, "commonNumbersOnly");
        ThresholdStrategy strategy = new ThresholdStrategy() {
            @Override
            public int getThreshold(String smellName) {
                return 0;
            }

            @Override
            public Set<BigDecimal> getExcludedMagicNumbers() {
                return Set.of(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE.negate());
            }
        };
        AnalysisContext context = context(fixture, strategy);

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldRespectConfiguredDetectionThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/MagicNumber_smelly.java");
        MethodDeclaration method = methodByName(fixture, "intLiteral");
        ThresholdStrategy strategy = mapBackedThresholds(Map.of(
                normalize("MagicNumberTest"), 1
        ));
        AnalysisContext context = context(fixture, strategy);

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForCleanFixture() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/MagicNumber_clean.java");
        MethodDeclaration method = methodByName(fixture, "usesConstantInAssertions");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(MethodDeclaration method, AnalysisContext context) {
        return rule.analyze(method, context).get(rule.getName());
    }

    private static ThresholdStrategy mapBackedThresholds(Map<String, Integer> values) {
        return smellName -> values.getOrDefault(normalize(smellName), 0);
    }

    private static String normalize(String smellName) {
        return smellName.replaceAll("[^a-zA-Z0-9]", "").toLowerCase(Locale.ROOT);
    }
}
