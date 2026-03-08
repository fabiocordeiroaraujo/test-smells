package io.testsmell.rule.dependency;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellDetail;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static io.testsmell.rule.RuleTestSupport.defaultContext;
import static io.testsmell.rule.RuleTestSupport.methodByName;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class SleepyTestRuleTest {

    private final SleepyTestRule rule = new SleepyTestRule();

    @Test
    void shouldDetectThreadSleepUsage() throws IOException {
        SmellDetail detail = detail("junit5/SleepyTest_smelly.java", "withThreadSleep");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("Thread.sleep");
    }

    @Test
    void shouldDetectTimeUnitSleepUsage() throws IOException {
        SmellDetail detail = detail("junit5/SleepyTest_smelly.java", "withTimeUnitSleep");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("TimeUnit.MILLISECONDS.sleep");
    }

    @Test
    void shouldDetectDurationBasedSleepUsage() throws IOException {
        SmellDetail detail = detail("junit5/SleepyTest_smelly.java", "withDurationSleep");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("Duration.ofMillis");
    }

    @Test
    void shouldNotFlagAwaitilityQualifiedUsage() throws IOException {
        SmellDetail detail = detail("junit5/SleepyTest_smelly.java", "withAwaitility");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldNotFlagAwaitilityStaticImportUsage() throws IOException {
        SmellDetail detail = detail("junit5/SleepyTest_clean.java", "withAwaitilityStaticImport");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneWhenThereIsNoSleepCall() throws IOException {
        SmellDetail detail = detail("junit5/SleepyTest_clean.java", "withoutSleep");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(String fixturePath, String methodName) throws IOException {
        CompilationUnit fixture = parseFixture(fixturePath);
        MethodDeclaration method = methodByName(fixture, methodName);
        AnalysisContext context = defaultContext(fixture);
        return rule.analyze(method, context).get(rule.getName());
    }
}
