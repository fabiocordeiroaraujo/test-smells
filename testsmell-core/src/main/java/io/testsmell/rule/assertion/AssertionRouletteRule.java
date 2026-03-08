package io.testsmell.rule.assertion;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;
import io.testsmell.util.AssertionUtils;

import java.util.List;
import java.util.Map;

public class AssertionRouletteRule extends AbstractSmellRule {

    @Override
    public String getName() {
        return "AssertionRoulette";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.ASSERTION;
    }

    @Override
    public boolean isMethodLevel() {
        return true;
    }

    @Override
    public Map<String, SmellDetail> analyze(MethodDeclaration method, AnalysisContext context) {
        if (method == null || method.getBody().isEmpty()) {
            return Map.of(getName(), SmellDetail.none());
        }

        List<Location> assertionsWithoutMessage = method.findAll(MethodCallExpr.class).stream()
                .filter(AssertionUtils::isAssertionCall)
                .filter(call -> !AssertionUtils.hasMessage(call))
                .map(AssertionRouletteRule::toLocation)
                .toList();

        int count = assertionsWithoutMessage.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, assertionsWithoutMessage)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static Location toLocation(MethodCallExpr methodCallExpr) {
        int line = methodCallExpr.getBegin().map(position -> position.line).orElse(0);
        int column = methodCallExpr.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, methodCallExpr.toString());
    }
}
