package io.testsmell.rule.design;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;

import java.util.Set;
import java.util.Map;

public class DefaultTestRule extends AbstractSmellRule {

    private static final Set<String> DEFAULT_TEST_NAMES = Set.of(
            "ExampleUnitTest",
            "ExampleInstrumentedTest",
            "ApplicationTest",
            "MainActivityTest",
            "ExampleTest",
            "MyTest",
            "SampleTest"
    );

    @Override
    public String getName() {
        return "DefaultTest";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.DESIGN;
    }

    @Override
    public boolean isMethodLevel() {
        return false;
    }

    @Override
    public Map<String, SmellDetail> analyzeClass(ClassOrInterfaceDeclaration clazz, AnalysisContext context) {
        if (clazz == null) {
            return Map.of(getName(), SmellDetail.none());
        }

        String className = clazz.getNameAsString();
        boolean detected = DEFAULT_TEST_NAMES.contains(className)
                || ("AppTest".equals(className) && !hasRealTestMethod(clazz, context));

        if (!detected || 1 <= threshold(context)) {
            return Map.of(getName(), SmellDetail.none());
        }

        int line = clazz.getBegin().map(position -> position.line).orElse(0);
        int column = clazz.getBegin().map(position -> position.column).orElse(0);
        Location location = new Location(line, column, "class " + className);
        return Map.of(getName(), SmellDetail.detected(1, java.util.List.of(location)));
    }

    private boolean hasRealTestMethod(ClassOrInterfaceDeclaration clazz, AnalysisContext context) {
        return clazz.getMethods().stream()
                .filter(method -> isTestMethod(method, context))
                .map(MethodDeclaration::getBody)
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::orElseThrow)
                .anyMatch(body -> !body.getStatements().isEmpty());
    }
}
