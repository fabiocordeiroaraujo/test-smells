package io.testsmell.rule.output;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.model.SmellDetail;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static io.testsmell.rule.RuleTestSupport.defaultContext;
import static io.testsmell.rule.RuleTestSupport.methodByName;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class SensitiveEqualityRuleTest {

    private final SensitiveEqualityRule rule = new SensitiveEqualityRule();

    @Test
    void shouldDetectToStringInsideAssertEquals() throws IOException {
        SmellDetail detail = detail("junit5/SensitiveEquality_smelly.java", "withAssertEqualsToString");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("toString()");
    }

    @Test
    void shouldDetectToStringInsideAssertThatIsEqualToScope() throws IOException {
        SmellDetail detail = detail("junit5/SensitiveEquality_smelly.java", "withAssertThatToString");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("toString()");
    }

    @Test
    void shouldDetectToStringInsideAssertThatIsEqualToArguments() throws IOException {
        SmellDetail detail = detail("junit5/SensitiveEquality_smelly.java", "withIsEqualToArgumentToString");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("toString()");
    }

    @Test
    void shouldReturnNoneWhenAssertionsDoNotUseToString() throws IOException {
        SmellDetail detail = detail("junit5/SensitiveEquality_clean.java", "withoutToStringInAssertion");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldIgnoreToStringOutsideAssertions() throws IOException {
        SmellDetail detail = detail("junit5/SensitiveEquality_clean.java", "toStringOutsideAssertion");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(String fixturePath, String methodName) throws IOException {
        CompilationUnit fixture = parseFixture(fixturePath);
        MethodDeclaration method = methodByName(fixture, methodName);
        return rule.analyze(method, defaultContext(fixture)).get(rule.getName());
    }
}