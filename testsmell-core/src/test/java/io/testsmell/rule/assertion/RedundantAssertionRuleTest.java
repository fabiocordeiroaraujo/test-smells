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

class RedundantAssertionRuleTest {

    private final RedundantAssertionRule rule = new RedundantAssertionRule();

    @Test
    void shouldDetectAssertEqualsWithSameLiteralValues() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/RedundantAssertion_smelly.java");
        MethodDeclaration method = methodByName(fixture, "literalEqualsLiteral");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("assertEquals(true, true)");
    }

    @Test
    void shouldDetectAssertTrueWithLiteralTrue() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/RedundantAssertion_smelly.java");
        MethodDeclaration method = methodByName(fixture, "assertTrueLiteral");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
    }

    @Test
    void shouldDetectAssertJIsEqualToComparingValueWithItself() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/RedundantAssertion_smelly.java");
        MethodDeclaration method = methodByName(fixture, "assertJSameValue");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("assertThat(value).isEqualTo(value)");
    }

    @Test
    void shouldNotDetectLegitimateAssertion() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/RedundantAssertion_smelly.java");
        MethodDeclaration method = methodByName(fixture, "legitimateAssertion");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldRespectConfiguredThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/RedundantAssertion_smelly.java");
        MethodDeclaration method = methodByName(fixture, "literalEqualsLiteral");
        AnalysisContext context = context(fixture, smellName -> 1);

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForCleanFixture() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/RedundantAssertion_clean.java");
        MethodDeclaration method = methodByName(fixture, "validAssertionsOnly");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(MethodDeclaration method, AnalysisContext context) {
        return rule.analyze(method, context).get(rule.getName());
    }
}
