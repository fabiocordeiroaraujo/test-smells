package io.testsmell.rule.assertion;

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

class AssertionRouletteRuleTest {

    private final AssertionRouletteRule rule = new AssertionRouletteRule();

    @Test
    void shouldReturnNoneWhenMethodHasNoAssertions() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/AssertionRoulette_smelly.java");
        MethodDeclaration method = methodByName(fixture, "noAssertions");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneWhenUnmessagedAssertionsAreAtDefaultThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/AssertionRoulette_smelly.java");
        MethodDeclaration method = methodByName(fixture, "oneWithoutMessage");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectWhenTwoAssertionsDoNotHaveMessages() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/AssertionRoulette_smelly.java");
        MethodDeclaration method = methodByName(fixture, "twoWithoutMessage");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(2);
        assertThat(detail.locations()).hasSize(2);
        assertThat(detail.locations()).allSatisfy(location -> {
            assertThat(location.line()).isGreaterThan(0);
            assertThat(location.column()).isGreaterThan(0);
        });
    }

    @Test
    void shouldDetectFiveAssertionsWithoutMessages() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/AssertionRoulette_smelly.java");
        MethodDeclaration method = methodByName(fixture, "fiveWithoutMessage");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(5);
        assertThat(detail.locations()).hasSize(5);
    }

    @Test
    void shouldCountAssertJAssertionWithoutAsDescription() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/AssertionRoulette_smelly.java");
        MethodDeclaration method = methodByName(fixture, "assertJWithoutDescription");
        AnalysisContext context = context(fixture, smellName -> 0);

        SmellDetail detail = detail(method, context);

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("assertThat(7).isEqualTo(7)");
    }

    @Test
    void shouldCountOnlyAssertionsWithoutMessageInMixedMethod() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/AssertionRoulette_smelly.java");
        MethodDeclaration method = methodByName(fixture, "mixedWithMessages");
        AnalysisContext context = context(fixture, smellName -> 0);

        SmellDetail detail = detail(method, context);

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("assertEquals(2, 2)");
    }

    @Test
    void shouldReturnNoneForCleanFixture() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/AssertionRoulette_clean.java");
        MethodDeclaration method = methodByName(fixture, "allWithMessages");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(MethodDeclaration method, AnalysisContext context) {
        return rule.analyze(method, context).get(rule.getName());
    }
}
