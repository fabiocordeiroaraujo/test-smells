package io.testsmell.rule.complexity;

import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;
import io.testsmell.util.ASTUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class VerboseTestRule extends AbstractSmellRule {

    @Override
    public String getName() {
        return "VerboseTest";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.COMPLEXITY;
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

        int statementCount = ASTUtils.countStatements(method);
        SmellDetail detail = statementCount > threshold(context)
                ? SmellDetail.detected(statementCount, methodRangeLocations(method))
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static List<Location> methodRangeLocations(MethodDeclaration method) {
        int startLine = method.getBegin().map(position -> position.line).orElse(0);
        int startColumn = method.getBegin().map(position -> position.column).orElse(0);
        int endLine = method.getEnd().map(position -> position.line).orElse(startLine);

        List<Location> locations = new ArrayList<>();
        if (startLine > 0) {
            locations.add(new Location(startLine, startColumn, method.getDeclarationAsString(false, false, false)));
        }

        if (endLine > 0 && endLine != startLine) {
            locations.add(new Location(endLine, 1, "end of " + method.getNameAsString()));
        }

        return List.copyOf(locations);
    }
}
