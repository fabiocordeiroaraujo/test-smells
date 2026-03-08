package io.testsmell.rule.dependency;

import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;

import java.util.List;
import java.util.Map;

public class SleepyTestRule extends AbstractSmellRule {

    @Override
    public String getName() {
        return "SleepyTest";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.DEPENDENCY;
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

        if (usesAwaitility(method, context)) {
            return Map.of(getName(), SmellDetail.none());
        }

        List<Location> sleepLocations = method.findAll(MethodCallExpr.class).stream()
                .filter(call -> isSleepCall(call, context))
                .map(SleepyTestRule::toLocation)
                .toList();

        int count = sleepLocations.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, sleepLocations)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static boolean usesAwaitility(MethodDeclaration method, AnalysisContext context) {
        boolean hasAwaitilityImport = context != null
                && context.testUnit() != null
                && context.testUnit().getImports().stream()
                .map(ImportDeclaration::getNameAsString)
                .anyMatch(importName -> importName.startsWith("org.awaitility"));

        return method.findAll(MethodCallExpr.class).stream()
                .anyMatch(call -> "await".equals(call.getNameAsString())
                        && call.getScope().map(scope -> scope.toString().contains("Awaitility")).orElse(hasAwaitilityImport));
    }

    private static boolean isSleepCall(MethodCallExpr call, AnalysisContext context) {
        if (!"sleep".equals(call.getNameAsString())) {
            return false;
        }

        if (isThreadSleep(call) || isTimeUnitSleep(call)) {
            return true;
        }

        if (call.getScope().isEmpty() && hasStaticSleepImport(context)) {
            return true;
        }

        return hasJavaTimeDurationArgument(call);
    }

    private static boolean isThreadSleep(MethodCallExpr call) {
        String scope = call.getScope().map(Expression::toString).orElse("");
        return "Thread".equals(scope) || "java.lang.Thread".equals(scope);
    }

    private static boolean isTimeUnitSleep(MethodCallExpr call) {
        String scope = call.getScope().map(Expression::toString).orElse("");
        return scope.startsWith("TimeUnit")
                || scope.startsWith("java.util.concurrent.TimeUnit")
                || scope.contains(".TimeUnit.");
    }

    private static boolean hasStaticSleepImport(AnalysisContext context) {
        if (context == null || context.testUnit() == null) {
            return false;
        }

        return context.testUnit().getImports().stream()
                .filter(ImportDeclaration::isStatic)
                .anyMatch(importDeclaration -> {
                    String importName = importDeclaration.getNameAsString();
                    if ("java.lang.Thread.sleep".equals(importName)) {
                        return true;
                    }
                    if (importDeclaration.isAsterisk() && "java.lang.Thread".equals(importName)) {
                        return true;
                    }
                    return importName.startsWith("java.util.concurrent.TimeUnit");
                });
    }

    private static boolean hasJavaTimeDurationArgument(MethodCallExpr call) {
        return call.getArguments().stream()
                .map(Object::toString)
                .anyMatch(argument -> argument.contains("Duration."));
    }

    private static Location toLocation(MethodCallExpr call) {
        int line = call.getBegin().map(position -> position.line).orElse(0);
        int column = call.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, call.toString());
    }
}
