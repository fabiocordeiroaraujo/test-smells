package io.testsmell.rule.design;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellDetail;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static io.testsmell.rule.RuleTestSupport.defaultContext;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class GeneralFixtureRuleTest {

    private final GeneralFixtureRule rule = new GeneralFixtureRule();

    @Test
    void shouldReturnNoneWhenAllSetupFieldsAreUsedByAllTests() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/GeneralFixture_clean.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectFieldsMissingInSomeTests() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/GeneralFixture_smelly.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(2);
    }

    @Test
    void shouldReturnNoneWhenNoSetupMethodExists() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/GeneralFixture_no_setup.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForEmptySetupMethod() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/GeneralFixture_empty_setup.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldIgnoreShadowedLocalVariablesWhenCheckingFieldUsage() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/GeneralFixture_scope_smelly.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
    }

    private SmellDetail detail(CompilationUnit fixture, AnalysisContext context) {
        ClassOrInterfaceDeclaration clazz = fixture.findFirst(ClassOrInterfaceDeclaration.class).orElseThrow();
        return rule.analyzeClass(clazz, context).get(rule.getName());
    }
}
