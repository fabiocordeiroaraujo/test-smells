package io.testsmell.rule.assertion;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;
import io.testsmell.util.AssertionUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class DuplicateAssertRule extends AbstractSmellRule {

    @Override
    public String getName() {
        return "DuplicateAssert";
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

        Map<String, Integer> seenAssertions = new HashMap<>();
        List<Location> duplicatedAssertions = new ArrayList<>();

        method.findAll(MethodCallExpr.class).stream()
                .filter(AssertionUtils::isAssertionCall)
                .forEach(assertion -> {
                    String signature = assertionSignature(assertion);
                    int occurrences = seenAssertions.getOrDefault(signature, 0);
                    if (occurrences > 0) {
                        duplicatedAssertions.add(toLocation(assertion));
                    }
                    seenAssertions.put(signature, occurrences + 1);
                });

        int count = duplicatedAssertions.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, duplicatedAssertions)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static String assertionSignature(MethodCallExpr assertion) {
        String assertionName = AssertionUtils.getAssertionMethodName(assertion);
        String args = assertion.getArguments().stream()
                .map(Object::toString)
                .collect(Collectors.joining(","));
        return assertionName + "(" + args + ")";
    }

    private static Location toLocation(MethodCallExpr methodCallExpr) {
        int line = methodCallExpr.getBegin().map(position -> position.line).orElse(0);
        int column = methodCallExpr.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, methodCallExpr.toString());
    }
}
