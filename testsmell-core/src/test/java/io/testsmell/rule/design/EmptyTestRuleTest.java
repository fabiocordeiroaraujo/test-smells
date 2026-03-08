package io.testsmell.rule.design;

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

class EmptyTestRuleTest {

    private final EmptyTestRule rule = new EmptyTestRule();

    @Test
    void shouldDetectJUnit5MethodWithEmptyBody() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/EmptyTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "emptyBody");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
    }

    @Test
    void shouldDetectJUnit5MethodWithOnlyComment() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/EmptyTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "onlyComment");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
    }

    @Test
    void shouldReturnNoneForMethodWithStatement() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/EmptyTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "withStatement");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectJUnit4PublicVoidMethod() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/EmptyTest_smelly.java");
        MethodDeclaration method = methodByName(fixture, "emptyJUnit4Test");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
    }

    @Test
    void shouldReturnNoneForCleanFixture() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/EmptyTest_clean.java");
        MethodDeclaration method = methodByName(fixture, "withSingleStatement");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(MethodDeclaration method, AnalysisContext context) {
        return rule.analyze(method, context).get(rule.getName());
    }
}
