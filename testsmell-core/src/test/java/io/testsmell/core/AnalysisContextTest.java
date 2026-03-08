package io.testsmell.core;

import com.github.javaparser.ast.CompilationUnit;
import io.testsmell.framework.TestFramework;
import io.testsmell.threshold.DefaultThresholds;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AnalysisContextTest {

    @Test
    void shouldCreateContextUsingConvenienceConstructor() {
        AnalysisContext context = new AnalysisContext(new DefaultThresholds(), new CompilationUnit(), "project");

        assertThat(context.productionUnit()).isEmpty();
        assertThat(context.projectName()).isEqualTo("project");
        assertThat(context.threshold()).isSameAs(context.thresholdStrategy());
        assertThat(context.frameworkAdapter().getFramework()).isEqualTo(TestFramework.UNKNOWN);
    }

    @Test
    void shouldDefaultNullProductionUnitToEmptyOptional() {
        AnalysisContext context = new AnalysisContext(new DefaultThresholds(), new CompilationUnit(), null, "project");

        assertThat(context.productionUnit()).isEqualTo(Optional.empty());
        assertThat(context.frameworkAdapter()).isNotNull();
    }

    @Test
    void shouldRequireThresholdAndTestUnit() {
        assertThatThrownBy(() -> new AnalysisContext(null, new CompilationUnit(), "project"))
                .isInstanceOf(NullPointerException.class);

        assertThatThrownBy(() -> new AnalysisContext(new DefaultThresholds(), null, "project"))
                .isInstanceOf(NullPointerException.class);
    }
}
