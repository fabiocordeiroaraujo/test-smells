package io.testsmell.rule.complexity;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;
import io.testsmell.util.ASTUtils;

import java.util.List;
import java.util.Map;

public class ConditionalTestLogicRule extends AbstractSmellRule {

    @Override
    public String getName() {
        return "ConditionalTestLogic";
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

        List<Location> locations = ASTUtils.getControlFlowNodes(method).stream()
                .map(ConditionalTestLogicRule::toLocation)
                .toList();

        int count = locations.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, locations)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static Location toLocation(Node node) {
        int line = node.getBegin().map(position -> position.line).orElse(0);
        int column = node.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, node.toString());
    }
}
