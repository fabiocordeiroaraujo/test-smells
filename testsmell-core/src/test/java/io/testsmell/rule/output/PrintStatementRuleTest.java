package io.testsmell.rule.output;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellDetail;
import io.testsmell.threshold.DefaultThresholds;
import io.testsmell.threshold.ThresholdStrategy;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

import static io.testsmell.rule.RuleTestSupport.context;
import static io.testsmell.rule.RuleTestSupport.defaultContext;
import static io.testsmell.rule.RuleTestSupport.methodByName;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class PrintStatementRuleTest {

    private final PrintStatementRule rule = new PrintStatementRule();

    @Test
    void shouldDetectSystemOutPrintln() throws IOException {
        SmellDetail detail = detail("junit5/PrintStatement_smelly.java", "withPrintln");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("System.out.println");
    }

    @Test
    void shouldDetectSystemOutPrintAndPrintfAndFormat() throws IOException {
        SmellDetail printDetail = detail("junit5/PrintStatement_smelly.java", "withPrint");
        SmellDetail printfDetail = detail("junit5/PrintStatement_smelly.java", "withPrintf");
        SmellDetail formatDetail = detail("junit5/PrintStatement_smelly.java", "withFormat");

        assertThat(printDetail.detected()).isTrue();
        assertThat(printDetail.locations().get(0).snippet()).contains("System.out.print");
        assertThat(printfDetail.detected()).isTrue();
        assertThat(printfDetail.locations().get(0).snippet()).contains("System.out.printf");
        assertThat(formatDetail.detected()).isTrue();
        assertThat(formatDetail.locations().get(0).snippet()).contains("System.out.format");
    }

    @Test
    void shouldDetectSystemErrPrintln() throws IOException {
        SmellDetail detail = detail("junit5/PrintStatement_smelly.java", "withSystemErr");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("System.err.println");
    }

    @Test
    void shouldReturnNoneForMethodWithoutPrint() throws IOException {
        SmellDetail detail = detail("junit5/PrintStatement_clean.java", "withoutPrint");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldIgnoreLoggerCallsByDefault() throws IOException {
        SmellDetail detail = detail("junit5/PrintStatement_smelly.java", "withLoggerInfo");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectLoggerCallsWhenEnabled() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/PrintStatement_smelly.java");
        MethodDeclaration infoMethod = methodByName(fixture, "withLoggerInfo");
        MethodDeclaration debugMethod = methodByName(fixture, "withLoggerDebug");
        AnalysisContext loggerEnabledContext = context(fixture, thresholds(Map.of(
                normalize("PrintStatementIncludeLogger"), 1
        )));

        SmellDetail infoDetail = rule.analyze(infoMethod, loggerEnabledContext).get(rule.getName());
        SmellDetail debugDetail = rule.analyze(debugMethod, loggerEnabledContext).get(rule.getName());

        assertThat(infoDetail.detected()).isTrue();
        assertThat(infoDetail.locations().get(0).snippet()).contains("logger.info");
        assertThat(debugDetail.detected()).isTrue();
        assertThat(debugDetail.locations().get(0).snippet()).contains("logger.debug");
    }

    @Test
    void shouldIgnoreNonTestMethods() throws IOException {
        SmellDetail detail = detail("junit5/PrintStatement_smelly.java", "helperWithPrint");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(String fixturePath,
                               String methodName,
                               AnalysisContext context) throws IOException {
        CompilationUnit fixture = parseFixture(fixturePath);
        MethodDeclaration method = methodByName(fixture, methodName);
        return rule.analyze(method, context).get(rule.getName());
    }

    private SmellDetail detail(String fixturePath, String methodName) throws IOException {
        CompilationUnit fixture = parseFixture(fixturePath);
        MethodDeclaration method = methodByName(fixture, methodName);
        return rule.analyze(method, defaultContext(fixture)).get(rule.getName());
    }

    private static ThresholdStrategy thresholds(Map<String, Integer> overrides) {
        ThresholdStrategy fallback = new DefaultThresholds();
        return smellName -> overrides.getOrDefault(normalize(smellName), fallback.getThreshold(smellName));
    }

    private static String normalize(String smellName) {
        return smellName.replaceAll("[^a-zA-Z0-9]", "").toLowerCase(Locale.ROOT);
    }
}