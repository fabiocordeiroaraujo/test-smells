package io.testsmell.rule.dependency;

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

class ResourceOptimismRuleTest {

    private final ResourceOptimismRule rule = new ResourceOptimismRule();

    @Test
    void shouldDetectFileUsageWithoutExistenceCheck() throws IOException {
        SmellDetail detail = detail("junit5/ResourceOptimism_smelly.java", "fileWithoutCheck");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("new File");
    }

    @Test
    void shouldReturnNoneWhenFileUsesExistsCheck() throws IOException {
        SmellDetail detail = detail("junit5/ResourceOptimism_clean.java", "fileWithExistsCheck");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectPathOfUsageWithoutExistenceCheck() throws IOException {
        SmellDetail detail = detail("junit5/ResourceOptimism_smelly.java", "pathWithoutCheck");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("Path.of");
    }

    @Test
    void shouldDetectPathsGetUsageWithoutExistenceCheck() throws IOException {
        SmellDetail detail = detail("junit5/ResourceOptimism_smelly.java", "pathsGetWithoutCheck");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("Paths.get");
    }

    @Test
    void shouldReturnNoneWhenFilesExistsIsUsed() throws IOException {
        SmellDetail detail = detail("junit5/ResourceOptimism_clean.java", "pathWithFilesExistsCheck");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneWhenFilesIsRegularFileIsUsed() throws IOException {
        SmellDetail detail = detail("junit5/ResourceOptimism_clean.java", "pathWithFilesIsRegularFileCheck");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForMethodWithoutResourceUsage() throws IOException {
        SmellDetail detail = detail("junit5/ResourceOptimism_clean.java", "noResourceUsage");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(String fixturePath, String methodName) throws IOException {
        CompilationUnit fixture = parseFixture(fixturePath);
        MethodDeclaration method = methodByName(fixture, methodName);
        AnalysisContext context = defaultContext(fixture);
        return rule.analyze(method, context).get(rule.getName());
    }
}
