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

class DefaultTestRuleTest {

    private final DefaultTestRule rule = new DefaultTestRule();

    @Test
    void shouldDetectExampleUnitTestPattern() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DefaultTest_smelly.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
    }

    @Test
    void shouldDetectApplicationTestPattern() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DefaultTest_application_smelly.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
    }

    @Test
    void shouldDetectMainActivityTestPattern() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DefaultTest_mainactivity_smelly.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
    }

    @Test
    void shouldDetectMyTestPattern() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DefaultTest_mytest_smelly.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
    }

    @Test
    void shouldDetectAppTestWhenItHasNoRealTests() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DefaultTest_apptest_placeholder.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
    }

    @Test
    void shouldNotDetectAppTestWhenItHasRealTests() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DefaultTest_apptest_real.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForMeaningfulClassName() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DefaultTest_clean.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(CompilationUnit fixture, AnalysisContext context) {
        ClassOrInterfaceDeclaration clazz = fixture.findFirst(ClassOrInterfaceDeclaration.class).orElseThrow();
        return rule.analyzeClass(clazz, context).get(rule.getName());
    }
}
