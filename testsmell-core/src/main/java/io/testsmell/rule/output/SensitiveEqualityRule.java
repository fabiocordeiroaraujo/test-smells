package io.testsmell.rule.output;

import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.MethodDeclaration;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class SensitiveEqualityRule extends AbstractSmellRule {

    private static final Set<String> JUNIT_EQUALITY_ASSERTIONS = Set.of("assertEquals", "assertNotEquals");
    private static final Set<String> ASSERTJ_EQUALITY_METHODS = Set.of("isEqualTo", "isNotEqualTo");

    @Override
    public String getName() {
        return "SensitiveEquality";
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

        List<Location> toStringLocations = new ArrayList<>();

        method.findAll(MethodCallExpr.class).forEach(call -> {
            String methodName = call.getNameAsString();
            if (JUNIT_EQUALITY_ASSERTIONS.contains(methodName)) {
                collectToStringCallsFromClassicEqualityAssertion(call, toStringLocations);
                return;
            }

            if (ASSERTJ_EQUALITY_METHODS.contains(methodName)) {
                collectToStringCallsFromAssertJEqualityAssertion(call, toStringLocations);
            }
        });

        int count = toStringLocations.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, toStringLocations)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static void collectToStringCallsFromClassicEqualityAssertion(MethodCallExpr assertionCall,
                                                                          List<Location> locations) {
        comparedOperands(assertionCall).ifPresent(operands -> {
            collectToStringCalls(operands.left(), locations);
            collectToStringCalls(operands.right(), locations);
        });
    }

    private static void collectToStringCallsFromAssertJEqualityAssertion(MethodCallExpr assertionCall,
                                                                          List<Location> locations) {
        if (assertionCall.getArguments().size() != 1) {
            return;
        }

        collectToStringCalls(assertionCall.getArgument(0), locations);
        findAssertJActualOperand(assertionCall).ifPresent(actualOperand -> collectToStringCalls(actualOperand, locations));
    }

    private static void collectToStringCalls(Expression expression, List<Location> locations) {
        expression.findAll(MethodCallExpr.class).stream()
                .filter(SensitiveEqualityRule::isToStringCall)
                .map(SensitiveEqualityRule::toLocation)
                .forEach(locations::add);
    }

    private static Optional<ComparedOperands> comparedOperands(MethodCallExpr assertionCall) {
        NodeList<Expression> arguments = assertionCall.getArguments();
        if (arguments.size() < 2) {
            return Optional.empty();
        }

        int leftIndex = 0;
        int rightIndex = 1;

        Expression first = arguments.get(0);
        Expression last = arguments.get(arguments.size() - 1);

        if (isStringLike(first) && arguments.size() >= 3) {
            leftIndex = 1;
            rightIndex = 2;
        } else if (isMessageLike(last) && arguments.size() >= 3) {
            leftIndex = 0;
            rightIndex = 1;
        }

        return Optional.of(new ComparedOperands(arguments.get(leftIndex), arguments.get(rightIndex)));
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

    private static boolean isToStringCall(MethodCallExpr methodCallExpr) {
        return "toString".equals(methodCallExpr.getNameAsString())
                && methodCallExpr.getArguments().isEmpty();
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

    private record ComparedOperands(Expression left, Expression right) {
    }
}