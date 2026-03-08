package io.testsmell.rule.dependency;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellDetail;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static io.testsmell.rule.RuleTestSupport.context;
import static io.testsmell.rule.RuleTestSupport.defaultContext;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class DependentTestRuleTest {

    private final DependentTestRule rule = new DependentTestRule();

    @Test
    void shouldReturnEmptyMapForCleanFixture() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DependentTest_clean.java");

        Map<String, SmellDetail> details = details(fixture, defaultContext(fixture));

        assertThat(details).isEmpty();
    }

    @Test
    void shouldDetectDirectDependencyBetweenTests() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DependentTest_smelly.java");

        Map<String, SmellDetail> details = details(fixture, defaultContext(fixture));

        assertThat(details).containsKey("testB");
        assertThat(details.get("testB").count()).isEqualTo(1);
        assertThat(details.get("testB").locations()).hasSize(1);
        assertThat(details.get("testB").locations().get(0).snippet()).contains("testA()");
    }

    @Test
    void shouldNotFlagCallsToPrivateHelpers() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DependentTest_smelly.java");

        Map<String, SmellDetail> details = details(fixture, defaultContext(fixture));

        assertThat(details).doesNotContainKey("testHelperOnly");
    }

    @Test
    void shouldDetectDependencyChainsAcrossTests() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DependentTest_smelly.java");

        Map<String, SmellDetail> details = details(fixture, defaultContext(fixture));

        assertThat(details).containsKeys("testB", "testC");
        assertThat(details.get("testC").count()).isEqualTo(1);
        assertThat(details.get("testC").locations().get(0).snippet()).contains("testB()");
    }

    @Test
    void shouldIgnoreSelfRecursionAsDependency() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DependentTest_smelly.java");

        Map<String, SmellDetail> details = details(fixture, defaultContext(fixture));

        assertThat(details).doesNotContainKey("testSelfRecursion");
    }

    @Test
    void shouldRespectConfiguredThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DependentTest_smelly.java");
        AnalysisContext analysisContext = context(fixture, smellName -> 1);

        Map<String, SmellDetail> details = details(fixture, analysisContext);

        assertThat(details).containsOnlyKeys("testDoubleDependency");
        assertThat(details.get("testDoubleDependency").count()).isEqualTo(2);
    }

    private Map<String, SmellDetail> details(CompilationUnit fixture, AnalysisContext analysisContext) {
        ClassOrInterfaceDeclaration clazz = fixture.findFirst(ClassOrInterfaceDeclaration.class).orElseThrow();
        return rule.analyzeClass(clazz, analysisContext);
    }
}
