package io.testsmell.rule.design;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellDetail;
import io.testsmell.threshold.DefaultThresholds;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Optional;

import static io.testsmell.rule.RuleTestSupport.defaultContext;
import static io.testsmell.rule.RuleTestSupport.parseFixture;
import static org.assertj.core.api.Assertions.assertThat;

class LazyTestRuleTest {

    private final LazyTestRule rule = new LazyTestRule();

    @Test
    void shouldFallbackGracefullyWhenProductionFileIsMissing() throws IOException {
        CompilationUnit testFixture = parseFixture("junit5/LazyTest_smelly.java");

        SmellDetail detail = detail(testFixture, defaultContext(testFixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectWhenTwoTestsCallSameProductionMethod() throws IOException {
        CompilationUnit testFixture = parseFixture("junit5/LazyTest_smelly.java");
        CompilationUnit productionFixture = parseFixture("junit5/LazyTest_Production.java");

        SmellDetail detail = detail(testFixture, contextWithProduction(testFixture, productionFixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations()).extracting(location -> location.snippet()).anyMatch(snippet -> snippet.contains("samePath"));
    }

    @Test
    void shouldReturnNoneWhenEachTestCallsDifferentProductionMethod() throws IOException {
        CompilationUnit testFixture = parseFixture("junit5/LazyTest_clean.java");
        CompilationUnit productionFixture = parseFixture("junit5/LazyTest_Production.java");

        SmellDetail detail = detail(testFixture, contextWithProduction(testFixture, productionFixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldRespectConfiguredThreshold() throws IOException {
        CompilationUnit testFixture = parseFixture("junit5/LazyTest_smelly.java");
        CompilationUnit productionFixture = parseFixture("junit5/LazyTest_Production.java");
        AnalysisContext context = new AnalysisContext(smellName -> 1, testFixture, Optional.of(productionFixture), "test-project");

        SmellDetail detail = detail(testFixture, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneWhenClassHasSingleTestMethod() throws IOException {
        CompilationUnit testFixture = parseFixture("junit5/LazyTest_clean.java");
        CompilationUnit productionFixture = parseFixture("junit5/LazyTest_Production.java");
        ClassOrInterfaceDeclaration clazz = testFixture.findFirst(ClassOrInterfaceDeclaration.class).orElseThrow();
        clazz.getMembers().removeIf(member -> member instanceof com.github.javaparser.ast.body.MethodDeclaration method
                && "secondTestCallsSecondProductionMethod".equals(method.getNameAsString()));

        SmellDetail detail = rule.analyzeClass(clazz, contextWithProduction(testFixture, productionFixture)).get(rule.getName());

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(CompilationUnit fixture, AnalysisContext context) {
        ClassOrInterfaceDeclaration clazz = fixture.findFirst(ClassOrInterfaceDeclaration.class).orElseThrow();
        return rule.analyzeClass(clazz, context).get(rule.getName());
    }

    private AnalysisContext contextWithProduction(CompilationUnit testFixture, CompilationUnit productionFixture) {
        return new AnalysisContext(new DefaultThresholds(), testFixture, Optional.of(productionFixture), "test-project");
    }
}
