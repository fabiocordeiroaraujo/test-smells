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

class ConstructorInitializationRuleTest {

    private final ConstructorInitializationRule rule = new ConstructorInitializationRule();

    @Test
    void shouldReturnNoneWhenNoConstructorIsDeclared() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/ConstructorInit_clean.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldReturnNoneForEmptyDefaultConstructor() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/ConstructorInit_emptyConstructor.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldDetectConstructorWithSetupStatements() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/ConstructorInit_smelly.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
    }

    @Test
    void shouldDetectConstructorWithParameters() throws IOException {
        CompilationUnit fixture = parseFixture("junit5/ConstructorInit_param_smelly.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
    }

    @Test
    void shouldSupportJUnit4() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/ConstructorInit_smelly.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
    }

    @Test
    void shouldReturnNoneForJUnit4ClassUsingBeforeSetup() throws IOException {
        CompilationUnit fixture = parseFixture("junit4/ConstructorInit_clean.java");

        SmellDetail detail = detail(fixture, defaultContext(fixture));

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    private SmellDetail detail(CompilationUnit fixture, AnalysisContext context) {
        ClassOrInterfaceDeclaration clazz = fixture.findFirst(ClassOrInterfaceDeclaration.class).orElseThrow();
        return rule.analyzeClass(clazz, context).get(rule.getName());
    }
}
