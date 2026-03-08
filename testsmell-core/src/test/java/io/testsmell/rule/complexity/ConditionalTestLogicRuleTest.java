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

class ConditionalTestLogicRuleTest {

    private final ConditionalTestLogicRule rule = new ConditionalTestLogicRule();

    @Test
    void shouldDetectIfStatementInTestMethod() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/ConditionalTestLogic_smelly.java");
        MethodDeclaration method = methodByName(fixture, "ifControlFlow");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("if");
    }

    @Test
    void shouldDetectForStatementInTestMethod() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/ConditionalTestLogic_smelly.java");
        MethodDeclaration method = methodByName(fixture, "forControlFlow");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("for");
    }

    @Test
    void shouldDetectSwitchStatementInTestMethod() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/ConditionalTestLogic_smelly.java");
        MethodDeclaration method = methodByName(fixture, "switchControlFlow");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("switch");
    }

    @Test
    void shouldDetectTernaryOperatorInTestMethod() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/ConditionalTestLogic_smelly.java");
        MethodDeclaration method = methodByName(fixture, "ternaryControlFlow");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("?");
    }

    @Test
    void shouldDetectMultipleControlFlowStatementsInSameMethod() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/ConditionalTestLogic_smelly.java");
        MethodDeclaration method = methodByName(fixture, "whileAndDoControlFlow");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(2);
    }

    @Test
    void shouldRespectConfiguredThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/ConditionalTestLogic_smelly.java");
        MethodDeclaration method = methodByName(fixture, "ifControlFlow");
        AnalysisContext context = context(fixture, smellName -> 1);

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForCleanFixture() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/ConditionalTestLogic_clean.java");
        MethodDeclaration method = methodByName(fixture, "simpleAssertionOnly");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(MethodDeclaration method, AnalysisContext context) {
        return rule.analyze(method, context).get(rule.getName());
    }
}
