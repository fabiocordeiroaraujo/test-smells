package io.testsmell.rule.assertion;

import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TextBlockLiteralExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;
import io.testsmell.util.AssertionUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class RedundantAssertionRule extends AbstractSmellRule {

    private static final Set<String> EQUALITY_ASSERTIONS = Set.of(
            "assertEquals",
            "assertSame",
            "assertArrayEquals",
            "assertIterableEquals",
            "assertLinesMatch"
    );

    private static final Set<String> ASSERTJ_EQUALITY_METHODS = Set.of(
            "isEqualTo",
            "isSameAs"
    );

    @Override
    public String getName() {
        return "RedundantAssertion";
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

        List<Location> redundantAssertions = method.findAll(MethodCallExpr.class).stream()
                .filter(AssertionUtils::isAssertionCall)
                .filter(this::isRedundantAssertion)
                .map(RedundantAssertionRule::toLocation)
                .toList();

        int count = redundantAssertions.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, redundantAssertions)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private boolean isRedundantAssertion(MethodCallExpr assertionCall) {
        String methodName = assertionCall.getNameAsString();

        if ("assertTrue".equals(methodName)) {
            return isBooleanAssertionOnLiteral(assertionCall, true);
        }

        if ("assertFalse".equals(methodName)) {
            return isBooleanAssertionOnLiteral(assertionCall, false);
        }

        if (EQUALITY_ASSERTIONS.contains(methodName)) {
            return comparedOperands(assertionCall)
                    .map(pair -> sameExpression(pair.left(), pair.right()))
                    .orElse(false);
        }

        if (ASSERTJ_EQUALITY_METHODS.contains(methodName) && assertionCall.getArguments().size() == 1) {
            Optional<Expression> actual = findAssertJActualOperand(assertionCall);
            Expression expected = assertionCall.getArgument(0);
            return actual.map(expression -> sameExpression(expression, expected)).orElse(false);
        }

        return false;
    }

    private boolean isBooleanAssertionOnLiteral(MethodCallExpr assertionCall, boolean expectedValue) {
        return extractBooleanCondition(assertionCall)
                .filter(BooleanLiteralExpr.class::isInstance)
                .map(BooleanLiteralExpr.class::cast)
                .map(BooleanLiteralExpr::getValue)
                .filter(value -> value == expectedValue)
                .isPresent();
    }

    private static Optional<Expression> extractBooleanCondition(MethodCallExpr assertionCall) {
        NodeList<Expression> arguments = assertionCall.getArguments();
        if (arguments.isEmpty()) {
            return Optional.empty();
        }

        if (arguments.size() == 1) {
            return Optional.of(arguments.get(0));
        }

        Expression first = arguments.get(0);
        Expression last = arguments.get(arguments.size() - 1);

        if (isStringLike(first) && arguments.size() >= 2) {
            return Optional.of(arguments.get(1));
        }

        if (isMessageLike(last)) {
            return Optional.of(arguments.get(0));
        }

        return Optional.of(arguments.get(0));
    }

    private static Optional<ArgumentPair> comparedOperands(MethodCallExpr assertionCall) {
        NodeList<Expression> arguments = assertionCall.getArguments();
        if (arguments.size() < 2) {
            return Optional.empty();
        }

        Expression first = arguments.get(0);
        Expression last = arguments.get(arguments.size() - 1);

        int leftIndex = 0;
        int rightIndex = 1;

        if (isStringLike(first) && arguments.size() >= 3) {
            leftIndex = 1;
            rightIndex = 2;
        } else if (isMessageLike(last) && arguments.size() >= 3) {
            leftIndex = 0;
            rightIndex = 1;
        }

        return Optional.of(new ArgumentPair(arguments.get(leftIndex), arguments.get(rightIndex)));
    }

    private static Optional<Expression> findAssertJActualOperand(MethodCallExpr assertionCall) {
        Optional<Expression> scope = assertionCall.getScope();
        while (scope.isPresent()) {
            Expression scopedExpression = scope.orElseThrow();
            if (!(scopedExpression instanceof MethodCallExpr scopedMethodCall)) {
                return Optional.empty();
            }

            if ("assertThat".equals(scopedMethodCall.getNameAsString())
                    && !scopedMethodCall.getArguments().isEmpty()) {
                return Optional.of(scopedMethodCall.getArgument(0));
            }

            scope = scopedMethodCall.getScope();
        }

        return Optional.empty();
    }

    private static boolean sameExpression(Expression left, Expression right) {
        return normalize(left).equals(normalize(right));
    }

    private static String normalize(Expression expression) {
        return expression.toString().replaceAll("\\s+", "");
    }

    private static boolean isStringLike(Expression expression) {
        return expression instanceof StringLiteralExpr || expression instanceof TextBlockLiteralExpr;
    }

    private static boolean isMessageLike(Expression expression) {
        if (isStringLike(expression)) {
            return true;
        }

        if (expression instanceof LambdaExpr || expression instanceof MethodReferenceExpr) {
            return true;
        }

        if (expression instanceof ObjectCreationExpr objectCreationExpr) {
            return objectCreationExpr.getType().asString().contains("Supplier");
        }

        return false;
    }

    private static Location toLocation(MethodCallExpr methodCallExpr) {
        int line = methodCallExpr.getBegin().map(position -> position.line).orElse(0);
        int column = methodCallExpr.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, methodCallExpr.toString());
    }

    private record ArgumentPair(Expression left, Expression right) {
    }
}
