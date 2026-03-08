package io.testsmell.rule.assertion;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.DoubleLiteralExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LongLiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;
import io.testsmell.util.AssertionUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MagicNumberTestRule extends AbstractSmellRule {

    private static final String EXCLUDE_COMMON_NUMBERS_KEY = "MagicNumberTestExcludeCommonNumbers";
    private static final String EXCLUDE_COMMON_NUMBERS_KEY_ALIAS = "MagicNumberExcludeCommonNumbers";

    @Override
    public String getName() {
        return "MagicNumberTest";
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

        boolean excludeCommonNumbers = shouldExcludeCommonNumbers(context);
        Set<BigDecimal> excludedMagicNumbers = excludedMagicNumbers(context, excludeCommonNumbers);
        List<Location> magicNumbers = new ArrayList<>();

        method.findAll(MethodCallExpr.class).stream()
                .filter(AssertionUtils::isAssertionCall)
                .forEach(assertion -> assertion.getArguments().forEach(argument ->
                        collectNumericLiterals(argument).stream()
                    .filter(numericExpression -> !isExcludedNumber(numericExpression, excludedMagicNumbers))
                                .map(MagicNumberTestRule::toLocation)
                                .forEach(magicNumbers::add)
                ));

        int count = magicNumbers.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, magicNumbers)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static List<Expression> collectNumericLiterals(Expression expression) {
        List<Expression> numericExpressions = new ArrayList<>();

        expression.walk(Expression.class, candidate -> {
            if (candidate instanceof UnaryExpr unaryExpr
                    && unaryExpr.getOperator() == UnaryExpr.Operator.MINUS
                    && isNumericLiteral(unaryExpr.getExpression())) {
                numericExpressions.add(unaryExpr);
                return;
            }

            if (isNumericLiteral(candidate) && !isUnaryMinusOperand(candidate)) {
                numericExpressions.add(candidate);
            }
        });

        return numericExpressions;
    }

    private boolean shouldExcludeCommonNumbers(AnalysisContext context) {
        if (context == null || context.thresholdStrategy() == null) {
            return false;
        }

        return context.thresholdStrategy().getThreshold(EXCLUDE_COMMON_NUMBERS_KEY) > 0
                || context.thresholdStrategy().getThreshold(EXCLUDE_COMMON_NUMBERS_KEY_ALIAS) > 0;
    }

    private static Set<BigDecimal> excludedMagicNumbers(AnalysisContext context, boolean includeLegacyDefaults) {
        if (context == null || context.thresholdStrategy() == null) {
            return Set.of();
        }

        Set<BigDecimal> configuredValues = context.thresholdStrategy().getExcludedMagicNumbers();
        if (!configuredValues.isEmpty()) {
            return configuredValues;
        }

        if (includeLegacyDefaults) {
            return Set.of(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE.negate());
        }

        return Set.of();
    }

    private static boolean isExcludedNumber(Expression expression, Set<BigDecimal> configuredExcludedNumbers) {
        if (configuredExcludedNumbers.isEmpty()) {
            return false;
        }

        BigDecimal value = parseDecimalValue(expression);
        if (value == null) {
            return false;
        }

        BigDecimal normalizedValue = normalizeDecimal(value);
        return configuredExcludedNumbers.stream().anyMatch(excluded -> excluded.compareTo(normalizedValue) == 0);
    }

    private static boolean isNumericLiteral(Expression expression) {
        return expression instanceof IntegerLiteralExpr
                || expression instanceof LongLiteralExpr
                || expression instanceof DoubleLiteralExpr;
    }

    private static boolean isUnaryMinusOperand(Expression expression) {
        return expression.getParentNode()
                .filter(UnaryExpr.class::isInstance)
                .map(UnaryExpr.class::cast)
                .filter(parent -> parent.getOperator() == UnaryExpr.Operator.MINUS)
                .filter(parent -> parent.getExpression() == expression)
                .isPresent();
    }

    private static BigDecimal parseDecimalValue(Expression expression) {
        String raw = expression.toString()
                .replace("_", "")
                .trim();

        if (!raw.isEmpty() && Character.isLetter(raw.charAt(raw.length() - 1))) {
            raw = raw.substring(0, raw.length() - 1);
        }

        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static BigDecimal normalizeDecimal(BigDecimal value) {
        return value.stripTrailingZeros();
    }

    private static Location toLocation(Expression expression) {
        int line = expression.getBegin().map(position -> position.line).orElse(0);
        int column = expression.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, expression.toString());
    }
}
