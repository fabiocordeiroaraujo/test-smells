package io.testsmell.rule.design;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellDetail;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static io.testsmell.rule.RuleTestSupport.defaultContext;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class IgnoredTestRuleTest {

    private final IgnoredTestRule rule = new IgnoredTestRule();

    @Test
    void shouldDetectJUnit4IgnoreAnnotation() throws IOException {
        CompilationUnit fixture = parseFixture("mixed/IgnoredTest_smelly.java");

        Map<String, SmellDetail> details = details(fixture, defaultContext(fixture));

        assertThat(details).containsKey("legacyIgnored");
        assertThat(details.get("legacyIgnored").detected()).isTrue();
    }

    @Test
    void shouldDetectJUnit5DisabledAnnotation() throws IOException {
        CompilationUnit fixture = parseFixture("mixed/IgnoredTest_smelly.java");

        Map<String, SmellDetail> details = details(fixture, defaultContext(fixture));

        assertThat(details).containsKey("modernDisabled");
        assertThat(details.get("modernDisabled").detected()).isTrue();
    }

    @Test
    void shouldDetectTestNgDisabledFlag() throws IOException {
        CompilationUnit fixture = parseFixture("testng/IgnoredTest_smelly.java");

        Map<String, SmellDetail> details = details(fixture, defaultContext(fixture));

        assertThat(details).containsKey("disabledTestNgMethod");
        assertThat(details.get("disabledTestNgMethod").detected()).isTrue();
    }

    @Test
    void shouldNotDetectActiveMethodsAsIgnored() throws IOException {
        CompilationUnit fixture = parseFixture("mixed/IgnoredTest_smelly.java");

        Map<String, SmellDetail> details = details(fixture, defaultContext(fixture));

        assertThat(details).doesNotContainKey("activeLegacyTest");
    }

    @Test
    void shouldReturnEmptyMapWhenThereAreNoIgnoredTests() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/IgnoredTest_clean.java");

        Map<String, SmellDetail> details = details(fixture, defaultContext(fixture));

        assertThat(details).isEmpty();
    }

    private Map<String, SmellDetail> details(CompilationUnit fixture, AnalysisContext context) {
        ClassOrInterfaceDeclaration clazz = fixture.findFirst(ClassOrInterfaceDeclaration.class).orElseThrow();
        return rule.analyzeClass(clazz, context);
    }
}
