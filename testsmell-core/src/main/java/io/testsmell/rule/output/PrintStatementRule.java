package io.testsmell.rule.output;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class PrintStatementRule extends AbstractSmellRule {

    private static final Set<String> PRINT_METHODS = Set.of("print", "println", "printf", "format");
    private static final Set<String> LOGGER_METHODS = Set.of("debug", "info");
    private static final String INCLUDE_LOGGER_KEY = "PrintStatementIncludeLogger";
    private static final String INCLUDE_LOGGER_KEY_ALIAS = "PrintStatementDetectLogger";

    @Override
    public String getName() {
        return "PrintStatement";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.OUTPUT;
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

        boolean detectLoggerCalls = shouldDetectLoggerCalls(context);

        List<Location> printCalls = method.findAll(MethodCallExpr.class).stream()
                .filter(call -> isSystemPrintCall(call) || (detectLoggerCalls && isLoggerCall(call)))
                .map(PrintStatementRule::toLocation)
                .toList();

        int count = printCalls.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, printCalls)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static boolean isSystemPrintCall(MethodCallExpr methodCallExpr) {
        if (methodCallExpr.getScope().isEmpty()) {
            return false;
        }

        String scope = methodCallExpr.getScope().orElseThrow().toString();
        String methodName = methodCallExpr.getNameAsString();

        return ("System.out".equals(scope) || "System.err".equals(scope))
                && PRINT_METHODS.contains(methodName);
    }

    private static boolean isLoggerCall(MethodCallExpr methodCallExpr) {
        if (methodCallExpr.getScope().isEmpty() || !LOGGER_METHODS.contains(methodCallExpr.getNameAsString())) {
            return false;
        }

        String scope = methodCallExpr.getScope().orElseThrow().toString().toLowerCase(Locale.ROOT);
        return scope.equals("logger") || scope.endsWith(".logger") || scope.contains("logger.");
    }

    private static Location toLocation(MethodCallExpr methodCallExpr) {
        int line = methodCallExpr.getBegin().map(position -> position.line).orElse(0);
        int column = methodCallExpr.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, methodCallExpr.toString());
    }

    private boolean shouldDetectLoggerCalls(AnalysisContext context) {
        if (context == null || context.thresholdStrategy() == null) {
            return false;
        }

        return context.thresholdStrategy().getThreshold(INCLUDE_LOGGER_KEY) > 0
                || context.thresholdStrategy().getThreshold(INCLUDE_LOGGER_KEY_ALIAS) > 0;
    }
}