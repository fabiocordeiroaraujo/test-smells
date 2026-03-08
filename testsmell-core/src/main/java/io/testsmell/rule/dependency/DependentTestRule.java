package io.testsmell.rule.dependency;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class DependentTestRule extends AbstractSmellRule {

    @Override
    public String getName() {
        return "DependentTest";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.DEPENDENCY;
    }

    @Override
    public boolean isMethodLevel() {
        return false;
    }

    @Override
    public Map<String, SmellDetail> analyzeClass(ClassOrInterfaceDeclaration clazz, AnalysisContext context) {
        if (clazz == null) {
            return Map.of();
        }

        Set<String> testMethodNames = clazz.getMethods().stream()
                .filter(method -> isTestMethod(method, context))
                .map(MethodDeclaration::getNameAsString)
                .collect(Collectors.toSet());

        if (testMethodNames.isEmpty()) {
            return Map.of();
        }

        int threshold = threshold(context);
        Map<String, SmellDetail> dependentTests = new LinkedHashMap<>();

        for (MethodDeclaration method : clazz.getMethods()) {
            if (!isTestMethod(method, context) || method.getBody().isEmpty()) {
                continue;
            }

            String currentMethodName = method.getNameAsString();
            List<Location> dependencies = method.findAll(MethodCallExpr.class).stream()
                    .filter(DependentTestRule::isCallToSameClassMethod)
                    .filter(call -> testMethodNames.contains(call.getNameAsString()))
                    .filter(call -> !currentMethodName.equals(call.getNameAsString()))
                    .map(DependentTestRule::toLocation)
                    .toList();

            if (dependencies.size() > threshold) {
                dependentTests.put(currentMethodName, SmellDetail.detected(dependencies.size(), dependencies));
            }
        }

        return dependentTests;
    }

    private static boolean isCallToSameClassMethod(MethodCallExpr call) {
        return call.getScope().map(DependentTestRule::isSameClassScope).orElse(true);
    }

    private static boolean isSameClassScope(Expression expression) {
        return expression.isThisExpr() || expression.isSuperExpr();
    }

    private static Location toLocation(MethodCallExpr call) {
        int line = call.getBegin().map(position -> position.line).orElse(0);
        int column = call.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, call.toString());
    }
}
