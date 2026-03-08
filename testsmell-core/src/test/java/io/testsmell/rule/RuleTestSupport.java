package io.testsmell.rule;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.threshold.DefaultThresholds;
import io.testsmell.threshold.ThresholdStrategy;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class RuleTestSupport {

    private RuleTestSupport() {
    }

    public static CompilationUnit parseFixture(String relativePath) throws IOException {
        String resourcePath = "fixtures/" + relativePath;
        try (InputStream inputStream = RuleTestSupport.class.getClassLoader().getResourceAsStream(resourcePath)) {
            String source = new String(Objects.requireNonNull(inputStream).readAllBytes(), StandardCharsets.UTF_8);
            return StaticJavaParser.parse(source);
        }
    }

    public static MethodDeclaration methodByName(CompilationUnit compilationUnit, String methodName) {
        return compilationUnit.findFirst(
                        MethodDeclaration.class,
                        method -> methodName.equals(method.getNameAsString()))
                .orElseThrow();
    }

    public static AnalysisContext defaultContext(CompilationUnit compilationUnit) {
        return new AnalysisContext(new DefaultThresholds(), compilationUnit, "test-project");
    }

    public static AnalysisContext context(CompilationUnit compilationUnit, ThresholdStrategy thresholdStrategy) {
        return new AnalysisContext(thresholdStrategy, compilationUnit, "test-project");
    }
}
