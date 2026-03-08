package io.testsmell.rule.design;

import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;

import java.util.Map;

public class EmptyTestRule extends AbstractSmellRule {

    @Override
    public String getName() {
        return "EmptyTest";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.DESIGN;
    }

    @Override
    public boolean isMethodLevel() {
        return true;
    }

    @Override
    public Map<String, SmellDetail> analyze(MethodDeclaration method, AnalysisContext context) {
        if (method == null || !isTestMethod(method, context)) {
            return Map.of(getName(), SmellDetail.none());
        }

        boolean emptyBody = method.getBody().isEmpty()
                || method.getBody().orElseThrow().getStatements().isEmpty();

        if (!emptyBody || 1 <= threshold(context)) {
            return Map.of(getName(), SmellDetail.none());
        }

        int line = method.getBegin().map(position -> position.line).orElse(0);
        int column = method.getBegin().map(position -> position.column).orElse(0);
        Location location = new Location(line, column, method.getDeclarationAsString(false, false, false));
        return Map.of(getName(), SmellDetail.detected(1, java.util.List.of(location)));
    }
}
