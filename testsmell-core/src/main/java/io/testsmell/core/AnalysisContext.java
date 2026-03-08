package io.testsmell.core;

import com.github.javaparser.ast.CompilationUnit;
import io.testsmell.framework.TestFrameworkAdapter;
import io.testsmell.framework.TestFrameworkDetector;
import io.testsmell.threshold.ThresholdStrategy;

import java.util.Objects;
import java.util.Optional;

public record AnalysisContext(
        ThresholdStrategy thresholdStrategy,
        CompilationUnit testUnit,
        Optional<CompilationUnit> productionUnit,
        TestFrameworkAdapter frameworkAdapter,
        String projectName
) {

    private static final TestFrameworkDetector FRAMEWORK_DETECTOR = new TestFrameworkDetector();

    public AnalysisContext(ThresholdStrategy thresholdStrategy,
                           CompilationUnit testUnit,
                           Optional<CompilationUnit> productionUnit,
                           TestFrameworkAdapter frameworkAdapter,
                           String projectName) {
        this.thresholdStrategy = Objects.requireNonNull(thresholdStrategy, "thresholdStrategy is required");
        this.testUnit = Objects.requireNonNull(testUnit, "testUnit is required");
        this.productionUnit = productionUnit == null ? Optional.empty() : productionUnit;
        this.frameworkAdapter = frameworkAdapter == null
                ? FRAMEWORK_DETECTOR.getAdapter(this.testUnit)
                : frameworkAdapter;
        this.projectName = Objects.requireNonNullElse(projectName, "");
    }

    public AnalysisContext(ThresholdStrategy thresholdStrategy,
                           CompilationUnit testUnit,
                           Optional<CompilationUnit> productionUnit,
                           String projectName) {
        this(thresholdStrategy, testUnit, productionUnit, null, projectName);
    }

    public AnalysisContext(ThresholdStrategy thresholdStrategy, CompilationUnit testUnit, String projectName) {
        this(thresholdStrategy, testUnit, Optional.empty(), null, projectName);
    }

    public ThresholdStrategy threshold() {
        return thresholdStrategy;
    }
}
