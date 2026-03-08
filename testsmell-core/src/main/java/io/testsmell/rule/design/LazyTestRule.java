package io.testsmell.rule.design;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;
import io.testsmell.util.ASTUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class LazyTestRule extends AbstractSmellRule {

    private static final Logger LOGGER = LoggerFactory.getLogger(LazyTestRule.class);

    @Override
    public String getName() {
        return "LazyTest";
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

        Optional<CompilationUnit> productionUnit = context == null ? Optional.empty() : context.productionUnit();
        if (productionUnit.isEmpty()) {
            LOGGER.warn("Skipping LazyTest analysis for class '{}' because production unit is not available", clazz.getNameAsString());
            return Map.of(getName(), SmellDetail.none());
        }

        List<MethodDeclaration> testMethods = clazz.getMethods().stream()
                .filter(method -> isTestMethod(method, context))
                .toList();
        if (testMethods.size() < 2) {
            return Map.of(getName(), SmellDetail.none());
        }

        Map<String, Set<String>> productionMethodToTests = new LinkedHashMap<>();
        Map<String, List<Location>> productionMethodLocations = new LinkedHashMap<>();

        for (MethodDeclaration testMethod : testMethods) {
            Map<String, MethodCallExpr> distinctCallsInMethod = new LinkedHashMap<>();
            for (MethodCallExpr productionCall : ASTUtils.extractProductionMethodCalls(testMethod, productionUnit.orElseThrow())) {
                distinctCallsInMethod.putIfAbsent(productionCall.getNameAsString(), productionCall);
            }

            for (Map.Entry<String, MethodCallExpr> entry : distinctCallsInMethod.entrySet()) {
                String productionMethodName = entry.getKey();
                MethodCallExpr call = entry.getValue();

                productionMethodToTests.computeIfAbsent(productionMethodName, ignored -> new LinkedHashSet<>())
                        .add(testMethod.getNameAsString());
                productionMethodLocations.computeIfAbsent(productionMethodName, ignored -> new ArrayList<>())
                        .add(toLocation(call));
            }
        }

        List<Location> duplicatedMethodLocations = productionMethodToTests.entrySet().stream()
                .filter(entry -> entry.getValue().size() > 1)
                .flatMap(entry -> productionMethodLocations.getOrDefault(entry.getKey(), List.of()).stream())
                .toList();

        int duplicatedProductionMethodCount = (int) productionMethodToTests.values().stream()
                .filter(testNames -> testNames.size() > 1)
                .count();

        SmellDetail detail = duplicatedProductionMethodCount > threshold(context)
                ? SmellDetail.detected(duplicatedProductionMethodCount, duplicatedMethodLocations)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static Location toLocation(MethodCallExpr methodCallExpr) {
        int line = methodCallExpr.getBegin().map(position -> position.line).orElse(0);
        int column = methodCallExpr.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, methodCallExpr.toString());
    }
}
