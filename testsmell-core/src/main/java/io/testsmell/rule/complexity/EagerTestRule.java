package io.testsmell.rule.complexity;

import com.github.javaparser.ast.CompilationUnit;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class EagerTestRule extends AbstractSmellRule {

    private static final Logger LOGGER = LoggerFactory.getLogger(EagerTestRule.class);

    @Override
    public String getName() {
        return "EagerTest";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.COMPLEXITY;
    }

    @Override
    public boolean isMethodLevel() {
        return true;
    }

    @Override
    public Map<String, SmellDetail> analyze(MethodDeclaration method, AnalysisContext context) {
        if (method == null || method.getBody().isEmpty() || !isTestMethod(method, context)) {
            return Map.of(getName(), SmellDetail.none());
        }

        Optional<CompilationUnit> productionUnit = context == null ? Optional.empty() : context.productionUnit();
        if (productionUnit.isEmpty()) {
            LOGGER.warn("Skipping EagerTest analysis for method '{}' because production unit is not available", method.getNameAsString());
            return Map.of(getName(), SmellDetail.none());
        }

        Map<String, Location> distinctProductionCalls = new LinkedHashMap<>();
        for (MethodCallExpr call : ASTUtils.extractProductionMethodCalls(method, productionUnit.orElseThrow())) {
            distinctProductionCalls.putIfAbsent(call.getNameAsString(), toLocation(call));
        }

        int distinctMethodCount = distinctProductionCalls.size();
        SmellDetail detail = distinctMethodCount > threshold(context)
                ? SmellDetail.detected(distinctMethodCount, new ArrayList<>(distinctProductionCalls.values()))
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static Location toLocation(MethodCallExpr call) {
        int line = call.getBegin().map(position -> position.line).orElse(0);
        int column = call.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, call.toString());
    }
}
