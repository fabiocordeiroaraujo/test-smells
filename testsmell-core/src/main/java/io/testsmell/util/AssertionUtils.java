package io.testsmell.util;

import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TextBlockLiteralExpr;

import java.util.Optional;
import java.util.Set;

public final class AssertionUtils {

    private static final Set<String> JUNIT_ASSERTION_METHODS = Set.of(
            "assertEquals", "assertTrue", "assertFalse", "assertNull",
            "assertNotNull", "assertSame", "assertNotSame", "assertArrayEquals",
            "assertThat", "fail", "assertThrows", "assertDoesNotThrow",
            "assertAll", "assertTimeout", "assertTimeoutPreemptively",
            "assertInstanceOf", "assertIterableEquals", "assertLinesMatch"
    );

    private static final Set<String> ASSERTJ_ENTRY_METHODS = Set.of(
            "assertThat", "assertThatThrownBy", "assertThatCode",
            "assertThatExceptionOfType", "assertThatNoException"
    );

    private static final Set<String> ASSERTION_CLASSES = Set.of(
            "org.junit.Assert",
            "org.junit.jupiter.api.Assertions",
            "org.assertj.core.api.Assertions",
            "org.assertj.core.api.BDDAssertions",
            "org.hamcrest.MatcherAssert",
            "org.testng.Assert"
    );

    private static final Set<String> ASSERTJ_ASSERTION_CLASSES = Set.of(
            "org.assertj.core.api.Assertions",
            "org.assertj.core.api.BDDAssertions",
            "org.assertj.core.api.AssertionsForClassTypes",
            "Assertions",
            "BDDAssertions",
            "AssertionsForClassTypes"
    );

    private static final Set<String> ASSERTJ_DESCRIPTION_METHODS = Set.of(
            "as",
            "describedAs"
    );

    private static final Set<String> MESSAGE_LAST_REQUIRES_THREE_ARGS = Set.of(
            "assertEquals",
            "assertArrayEquals",
            "assertIterableEquals",
            "assertLinesMatch",
            "assertThrows",
            "assertDoesNotThrow",
            "assertTimeout",
            "assertTimeoutPreemptively",
            "assertInstanceOf"
    );

    private AssertionUtils() {
    }

    public static boolean isAssertionCall(MethodCallExpr methodCallExpr) {
        if (methodCallExpr == null) {
            return false;
        }

        if (isDirectFrameworkAssertion(methodCallExpr)) {
            return true;
        }

        return isAssertJFluentAssertion(methodCallExpr);
    }

    public static boolean hasMessage(MethodCallExpr methodCallExpr) {
        if (methodCallExpr == null || !isAssertionCall(methodCallExpr)) {
            return false;
        }

        if (isAssertJChainCall(methodCallExpr)) {
            return hasAssertJDescription(methodCallExpr);
        }

        int argCount = methodCallExpr.getArguments().size();
        if (argCount == 0) {
            return false;
        }

        String methodName = methodCallExpr.getNameAsString();
        Expression firstArgument = methodCallExpr.getArgument(0);
        Expression lastArgument = methodCallExpr.getArgument(argCount - 1);

        if ("assertThat".equals(methodName) && argCount >= 3 && isStringLike(firstArgument)) {
            return true;
        }

        if ("assertEquals".equals(methodName) && argCount >= 3 && isStringLike(firstArgument)) {
            return true;
        }

        if (supportsMessageAtEnd(methodName, argCount)
                && (isStringLike(lastArgument) || isMessageSupplier(lastArgument))) {
            return true;
        }

        return supportsMessageAtStart(methodName, argCount) && isStringLike(firstArgument);
    }

    public static String getAssertionMethodName(MethodCallExpr methodCallExpr) {
        if (methodCallExpr == null) {
            return "";
        }

        String methodName = methodCallExpr.getNameAsString();
        if (isAssertJChainCall(methodCallExpr) && !ASSERTJ_ENTRY_METHODS.contains(methodName)) {
            return "assertThat." + methodName;
        }

        return methodName;
    }

    public static boolean isAssertionClass(String className) {
        if (className == null || className.isBlank()) {
            return false;
        }

        if (ASSERTION_CLASSES.contains(className)) {
            return true;
        }

        String simpleName = toSimpleName(className);
        return ASSERTION_CLASSES.stream()
                .map(AssertionUtils::toSimpleName)
                .anyMatch(simpleName::equals);
    }

    private static boolean isDirectFrameworkAssertion(MethodCallExpr methodCallExpr) {
        String methodName = methodCallExpr.getNameAsString();

        if (!JUNIT_ASSERTION_METHODS.contains(methodName)) {
            return false;
        }

        if ("assertThat".equals(methodName)) {
            return isHamcrestOrJUnitAssertThat(methodCallExpr);
        }

        if (methodCallExpr.getScope().isEmpty()) {
            return true;
        }

        String scopeName = extractScopeName(methodCallExpr.getScope().orElseThrow());
        return isAssertionClass(scopeName) || "Assert".equals(scopeName) || "Assertions".equals(scopeName);
    }

    private static boolean isHamcrestOrJUnitAssertThat(MethodCallExpr methodCallExpr) {
        int argCount = methodCallExpr.getArguments().size();
        if (argCount >= 2 && !isAssertJEntryCall(methodCallExpr)) {
            return true;
        }

        if (methodCallExpr.getScope().isEmpty()) {
            return false;
        }

        String scopeName = extractScopeName(methodCallExpr.getScope().orElseThrow());
        return "MatcherAssert".equals(scopeName)
                || "org.hamcrest.MatcherAssert".equals(scopeName)
                || "Assert".equals(scopeName)
                || "org.junit.Assert".equals(scopeName);
    }

    private static boolean isAssertJFluentAssertion(MethodCallExpr methodCallExpr) {
        Optional<MethodCallExpr> assertJEntry = findAssertJEntryCall(methodCallExpr);
        if (assertJEntry.isEmpty()) {
            return false;
        }

        String methodName = methodCallExpr.getNameAsString();
        return !ASSERTJ_ENTRY_METHODS.contains(methodName)
                && !ASSERTJ_DESCRIPTION_METHODS.contains(methodName);
    }

    private static Optional<MethodCallExpr> findAssertJEntryCall(MethodCallExpr methodCallExpr) {
        MethodCallExpr cursor = methodCallExpr;
        while (true) {
            if (isAssertJEntryCall(cursor)) {
                return Optional.of(cursor);
            }

            Optional<Expression> scope = cursor.getScope();
            if (scope.isEmpty() || !(scope.get() instanceof MethodCallExpr next)) {
                return Optional.empty();
            }

            cursor = next;
        }
    }

    private static boolean isAssertJChainCall(MethodCallExpr methodCallExpr) {
        return findAssertJEntryCall(methodCallExpr).isPresent();
    }

    private static boolean isAssertJEntryCall(MethodCallExpr methodCallExpr) {
        String methodName = methodCallExpr.getNameAsString();
        if (!ASSERTJ_ENTRY_METHODS.contains(methodName)) {
            return false;
        }

        if ("assertThat".equals(methodName) && methodCallExpr.getArguments().size() > 1) {
            return false;
        }

        if (methodCallExpr.getScope().isEmpty()) {
            return true;
        }

        String scopeName = extractScopeName(methodCallExpr.getScope().orElseThrow());
        return ASSERTJ_ASSERTION_CLASSES.contains(scopeName)
                || ASSERTJ_ASSERTION_CLASSES.contains(toSimpleName(scopeName));
    }

    private static boolean hasAssertJDescription(MethodCallExpr methodCallExpr) {
        MethodCallExpr cursor = methodCallExpr;
        while (true) {
            if (ASSERTJ_DESCRIPTION_METHODS.contains(cursor.getNameAsString())
                    && !cursor.getArguments().isEmpty()
                    && isStringLike(cursor.getArgument(0))) {
                return true;
            }

            Optional<Expression> scope = cursor.getScope();
            if (scope.isEmpty() || !(scope.get() instanceof MethodCallExpr next)) {
                return false;
            }
            cursor = next;
        }
    }

    private static boolean supportsMessageAtEnd(String methodName, int argCount) {
        if (MESSAGE_LAST_REQUIRES_THREE_ARGS.contains(methodName)) {
            return argCount >= 3;
        }

        return JUNIT_ASSERTION_METHODS.contains(methodName) && argCount >= 2;
    }

    private static boolean supportsMessageAtStart(String methodName, int argCount) {
        if ("assertThat".equals(methodName)) {
            return argCount >= 3;
        }

        if ("assertEquals".equals(methodName)) {
            return argCount >= 3;
        }

        return JUNIT_ASSERTION_METHODS.contains(methodName) && argCount >= 2;
    }

    private static boolean isStringLike(Expression expression) {
        return expression instanceof StringLiteralExpr
                || expression instanceof TextBlockLiteralExpr;
    }

    private static boolean isMessageSupplier(Expression expression) {
        if (expression instanceof LambdaExpr || expression instanceof MethodReferenceExpr) {
            return true;
        }

        if (expression instanceof ObjectCreationExpr objectCreationExpr) {
            String typeName = objectCreationExpr.getType().asString();
            return typeName.contains("Supplier");
        }

        return false;
    }

    private static String extractScopeName(Expression scopeExpression) {
        if (scopeExpression instanceof NameExpr nameExpr) {
            return nameExpr.getNameAsString();
        }

        if (scopeExpression instanceof FieldAccessExpr fieldAccessExpr) {
            return fieldAccessExpr.toString();
        }

        if (scopeExpression instanceof MethodCallExpr methodCallExpr) {
            return methodCallExpr.getNameAsString();
        }

        return scopeExpression.toString();
    }

    private static String toSimpleName(String value) {
        int separator = value.lastIndexOf('.');
        return separator < 0 ? value : value.substring(separator + 1);
    }
}