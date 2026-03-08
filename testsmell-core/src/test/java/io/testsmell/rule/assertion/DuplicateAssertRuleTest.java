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

class DuplicateAssertRuleTest {

    private final DuplicateAssertRule rule = new DuplicateAssertRule();

    @Test
    void shouldReturnNoneWhenThereAreNoDuplicates() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/DuplicateAssert_smelly.java");
        MethodDeclaration method = methodByName(fixture, "withoutDuplicates");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectSingleDuplicateAssertion() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/DuplicateAssert_smelly.java");
        MethodDeclaration method = methodByName(fixture, "oneDuplicate");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations()).hasSize(1);
        assertThat(detail.locations().get(0).snippet()).contains("assertEquals(value, 4)");
    }

    @Test
    void shouldDetectMultipleDuplicateAssertionsFromSecondOccurrenceOnward() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DuplicateAssert_smelly.java");
        MethodDeclaration method = methodByName(fixture, "multipleDuplicates");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(2);
        assertThat(detail.locations()).hasSize(2);
    }

    @Test
    void shouldDetectDuplicateAssertJChains() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DuplicateAssert_smelly.java");
        MethodDeclaration method = methodByName(fixture, "assertJDuplicate");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("assertThat(42).isEqualTo(42)");
    }

    @Test
    void shouldRespectConfiguredThreshold() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/DuplicateAssert_smelly.java");
        MethodDeclaration method = methodByName(fixture, "oneDuplicate");
        AnalysisContext context = context(fixture, smellName -> 1);

        SmellDetail detail = detail(method, context);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForCleanFixture() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/DuplicateAssert_clean.java");
        MethodDeclaration method = methodByName(fixture, "uniqueAssertions");

        SmellDetail detail = detail(method, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(MethodDeclaration method, AnalysisContext context) {
        return rule.analyze(method, context).get(rule.getName());
    }
}
