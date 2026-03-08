package io.testsmell.rule.design;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;

import java.util.List;
import java.util.Map;

public class ConstructorInitializationRule extends AbstractSmellRule {

    @Override
    public String getName() {
        return "ConstructorInitialization";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.DESIGN;
    }

    @Override
    public boolean isMethodLevel() {
        return false;
    }

    @Override
    public Map<String, SmellDetail> analyzeClass(ClassOrInterfaceDeclaration clazz, AnalysisContext context) {
        if (clazz == null || !hasTestMethod(clazz, context)) {
            return Map.of(getName(), SmellDetail.none());
        }

        List<Location> offendingConstructors = clazz.getConstructors().stream()
                .filter(this::isNonDefaultConstructor)
                .map(ConstructorInitializationRule::toLocation)
                .toList();

        SmellDetail detail = offendingConstructors.size() > threshold(context)
                ? SmellDetail.detected(offendingConstructors.size(), offendingConstructors)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private boolean hasTestMethod(ClassOrInterfaceDeclaration clazz, AnalysisContext context) {
        return clazz.getMethods().stream().anyMatch(method -> isTestMethod(method, context));
    }

    private boolean isNonDefaultConstructor(ConstructorDeclaration constructorDeclaration) {
        return !constructorDeclaration.getParameters().isEmpty()
                || !constructorDeclaration.getBody().getStatements().isEmpty();
    }

    private static Location toLocation(ConstructorDeclaration constructorDeclaration) {
        int line = constructorDeclaration.getBegin().map(position -> position.line).orElse(0);
        int column = constructorDeclaration.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, constructorDeclaration.getDeclarationAsString(false, false, false));
    }
}
