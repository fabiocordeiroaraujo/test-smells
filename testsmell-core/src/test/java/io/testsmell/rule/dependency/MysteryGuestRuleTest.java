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

class MysteryGuestRuleTest {

    private final MysteryGuestRule rule = new MysteryGuestRule();

    @Test
    void shouldDetectFileAccess() throws IOException {
        SmellDetail detail = detail("junit5/MysteryGuest_smelly.java", "withFile");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isGreaterThanOrEqualTo(1);
        assertThat(detail.locations().get(0).snippet()).contains("File");
    }

    @Test
    void shouldDetectUrlAccess() throws IOException {
        SmellDetail detail = detail("junit5/MysteryGuest_smelly.java", "withUrl");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isGreaterThanOrEqualTo(1);
        assertThat(detail.locations()).extracting(location -> location.snippet()).anyMatch(snippet -> snippet.contains("URL"));
    }

    @Test
    void shouldDetectJdbcAccess() throws IOException {
        SmellDetail detail = detail("junit5/MysteryGuest_smelly.java", "withJdbc");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.locations()).extracting(location -> location.snippet()).anyMatch(snippet -> snippet.contains("getConnection"));
    }

    @Test
    void shouldDetectHttpClientFactoryUsage() throws IOException {
        SmellDetail detail = detail("junit5/MysteryGuest_smelly.java", "withHttpClient");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.locations()).extracting(location -> location.snippet()).anyMatch(snippet -> snippet.contains("newHttpClient"));
    }

    @Test
    void shouldDetectOkHttpRestTemplateAndWebClient() throws IOException {
        SmellDetail detail = detail("junit5/MysteryGuest_smelly.java", "withModernHttpClients");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isGreaterThanOrEqualTo(3);
        assertThat(detail.locations()).extracting(location -> location.snippet()).anyMatch(snippet -> snippet.contains("OkHttpClient"));
        assertThat(detail.locations()).extracting(location -> location.snippet()).anyMatch(snippet -> snippet.contains("RestTemplate"));
        assertThat(detail.locations()).extracting(location -> location.snippet()).anyMatch(snippet -> snippet.contains("WebClient"));
    }

    @Test
    void shouldDetectEnvironmentAccess() throws IOException {
        SmellDetail detail = detail("junit5/MysteryGuest_smelly.java", "withEnvironment");

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isGreaterThanOrEqualTo(2);
        assertThat(detail.locations()).extracting(location -> location.snippet()).anyMatch(snippet -> snippet.contains("getenv"));
    }

    @Test
    void shouldReturnNoneForMethodWithoutExternalResources() throws IOException {
        SmellDetail detail = detail("junit5/MysteryGuest_clean.java", "usesInlineData");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldNotFlagAndroidSpecificTypes() throws IOException {
        SmellDetail detail = detail("junit5/MysteryGuest_clean.java", "androidTypeShouldNotCount");

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(String fixturePath, String methodName) throws IOException {
        CompilationUnit fixture = parseFixture(fixturePath);
        MethodDeclaration method = methodByName(fixture, methodName);
        AnalysisContext context = defaultContext(fixture);
        return rule.analyze(method, context).get(rule.getName());
    }
}
