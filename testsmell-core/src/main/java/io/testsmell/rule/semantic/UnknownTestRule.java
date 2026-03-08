package io.testsmell.rule.semantic;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;
import io.testsmell.util.AssertionUtils;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class UnknownTestRule extends AbstractSmellRule {

    private static final Set<String> ASSERTJ_ENTRY_ASSERTIONS = Set.of(
            "assertThatThrownBy",
            "assertThatCode",
            "assertThatExceptionOfType",
            "assertThatNoException"
    );

    @Override
    public String getName() {
        return "UnknownTest";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.SEMANTIC;
    }

    @Override
    public boolean isMethodLevel() {
        return true;
    }

    @Override
    public Map<String, SmellDetail> analyze(MethodDeclaration method, AnalysisContext context) {
        if (method == null || !isTestMethod(method)) {
            return Map.of(getName(), SmellDetail.none());
        }

        boolean hasAssertion = method.findAll(MethodCallExpr.class).stream()
                .anyMatch(this::isValidAssertionCall);

        if (hasAssertion || 1 <= threshold(context)) {
            return Map.of(getName(), SmellDetail.none());
        }

        int line = method.getBegin().map(position -> position.line).orElse(0);
        int column = method.getBegin().map(position -> position.column).orElse(0);
        Location location = new Location(line, column, method.getDeclarationAsString(false, false, false));
        return Map.of(getName(), SmellDetail.detected(1, java.util.List.of(location)));
    }

    private boolean isValidAssertionCall(MethodCallExpr methodCallExpr) {
        return AssertionUtils.isAssertionCall(methodCallExpr)
                || isAssertJEntryAssertion(methodCallExpr);
    }

    private static boolean isAssertJEntryAssertion(MethodCallExpr methodCallExpr) {
        String methodName = methodCallExpr.getNameAsString();
        if (!ASSERTJ_ENTRY_ASSERTIONS.contains(methodName)) {
            return false;
        }

        if (methodCallExpr.getScope().isEmpty()) {
            return true;
        }

        String scopeName = scopeName(methodCallExpr.getScope().orElseThrow()).toLowerCase(Locale.ROOT);
        return scopeName.endsWith("assertions")
                || scopeName.endsWith("bddassertions")
                || scopeName.endsWith("assertionsforclasstypes");
    }

    private static String scopeName(Expression expression) {
        if (expression instanceof NameExpr nameExpr) {
            return nameExpr.getNameAsString();
        }
        if (expression instanceof FieldAccessExpr fieldAccessExpr) {
            return fieldAccessExpr.toString();
        }
        return expression.toString();
    }
}
