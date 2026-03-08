package io.testsmell.rule.design;

import com.github.javaparser.Position;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.NameExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.framework.TestFrameworkAdapter;
import io.testsmell.framework.TestFrameworkDetector;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;
import io.testsmell.util.ASTUtils;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GeneralFixtureRule extends AbstractSmellRule {

    private static final TestFrameworkDetector FRAMEWORK_DETECTOR = new TestFrameworkDetector();

    @Override
    public String getName() {
        return "GeneralFixture";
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
        if (clazz == null) {
            return Map.of(getName(), SmellDetail.none());
        }

        List<MethodDeclaration> testMethods = clazz.getMethods().stream()
                .filter(method -> isTestMethod(method, context))
                .toList();
        if (testMethods.isEmpty()) {
            return Map.of(getName(), SmellDetail.none());
        }

        TestFrameworkAdapter adapter = context == null || context.testUnit() == null
            ? null
            : FRAMEWORK_DETECTOR.getAdapter(context.testUnit());

        List<MethodDeclaration> setupMethods = clazz.getMethods().stream()
            .filter(method -> isSetupMethod(method, adapter))
                .toList();
        if (setupMethods.isEmpty()) {
            return Map.of(getName(), SmellDetail.none());
        }

        Set<String> classFieldNames = classFieldNames(clazz);
        if (classFieldNames.isEmpty()) {
            return Map.of(getName(), SmellDetail.none());
        }

        Map<String, Location> setupFieldLocations = fieldsAssignedInSetup(setupMethods, classFieldNames, clazz);
        if (setupFieldLocations.isEmpty()) {
            return Map.of(getName(), SmellDetail.none());
        }

        Set<String> fieldsUsedByAllTests = new LinkedHashSet<>(setupFieldLocations.keySet());
        for (MethodDeclaration testMethod : testMethods) {
            Set<String> referencedFields = referencedClassFields(testMethod, classFieldNames, clazz);
            fieldsUsedByAllTests.retainAll(referencedFields);
        }

        Set<String> missingInSomeTest = new LinkedHashSet<>(setupFieldLocations.keySet());
        missingInSomeTest.removeAll(fieldsUsedByAllTests);

        if (missingInSomeTest.size() <= threshold(context)) {
            return Map.of(getName(), SmellDetail.none());
        }

        List<Location> locations = missingInSomeTest.stream()
                .map(setupFieldLocations::get)
                .filter(java.util.Objects::nonNull)
                .toList();

        return Map.of(getName(), SmellDetail.detected(missingInSomeTest.size(), locations));
    }

    private Set<String> classFieldNames(ClassOrInterfaceDeclaration clazz) {
        return clazz.getFields().stream()
                .flatMap(field -> field.getVariables().stream())
                .map(VariableDeclarator::getNameAsString)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
    }

    private Map<String, Location> fieldsAssignedInSetup(
            List<MethodDeclaration> setupMethods,
            Set<String> classFieldNames,
            ClassOrInterfaceDeclaration clazz
    ) {
        Map<String, Location> assignments = new LinkedHashMap<>();

        for (MethodDeclaration setupMethod : setupMethods) {
            for (AssignExpr assignExpr : setupMethod.findAll(AssignExpr.class)) {
                String fieldName = resolveAssignedField(assignExpr.getTarget(), setupMethod, classFieldNames, clazz);
                if (fieldName == null) {
                    continue;
                }
                assignments.putIfAbsent(fieldName, toLocation(assignExpr));
            }
        }

        return assignments;
    }

    private boolean isSetupMethod(MethodDeclaration methodDeclaration, TestFrameworkAdapter adapter) {
        if (adapter != null && adapter.isSetupMethod(methodDeclaration)) {
            return true;
        }

        return ASTUtils.hasAnnotation(methodDeclaration,
                "Before",
                "org.junit.Before",
                "BeforeEach",
                "org.junit.jupiter.api.BeforeEach",
                "BeforeMethod",
                "org.testng.annotations.BeforeMethod"
        );
    }

    private Set<String> referencedClassFields(
            MethodDeclaration method,
            Set<String> classFieldNames,
            ClassOrInterfaceDeclaration clazz
    ) {
        Set<String> referenced = new HashSet<>();

        for (NameExpr nameExpr : method.findAll(NameExpr.class)) {
            String name = nameExpr.getNameAsString();
            if (!classFieldNames.contains(name)) {
                continue;
            }
            if (!isShadowedInMethod(nameExpr, method)) {
                referenced.add(name);
            }
        }

        for (FieldAccessExpr fieldAccessExpr : method.findAll(FieldAccessExpr.class)) {
            String name = fieldAccessExpr.getNameAsString();
            if (!classFieldNames.contains(name) || !isClassFieldAccess(fieldAccessExpr, clazz)) {
                continue;
            }
            referenced.add(name);
        }

        return referenced;
    }

    private String resolveAssignedField(
            Expression target,
            MethodDeclaration method,
            Set<String> classFieldNames,
            ClassOrInterfaceDeclaration clazz
    ) {
        if (target instanceof NameExpr nameExpr) {
            String name = nameExpr.getNameAsString();
            if (classFieldNames.contains(name) && !isShadowedInMethod(nameExpr, method)) {
                return name;
            }
            return null;
        }

        if (target instanceof FieldAccessExpr fieldAccessExpr) {
            String name = fieldAccessExpr.getNameAsString();
            if (classFieldNames.contains(name) && isClassFieldAccess(fieldAccessExpr, clazz)) {
                return name;
            }
        }

        return null;
    }

    private boolean isClassFieldAccess(FieldAccessExpr fieldAccessExpr, ClassOrInterfaceDeclaration clazz) {
        Expression scope = fieldAccessExpr.getScope();
        if (scope.isThisExpr()) {
            return true;
        }
        if (scope.isNameExpr()) {
            return clazz.getNameAsString().equals(scope.asNameExpr().getNameAsString());
        }
        return false;
    }

    private boolean isShadowedInMethod(NameExpr nameExpr, MethodDeclaration method) {
        String targetName = nameExpr.getNameAsString();

        boolean shadowedByParameter = method.getParameters().stream()
                .map(Parameter::getNameAsString)
                .anyMatch(targetName::equals);
        if (shadowedByParameter) {
            return true;
        }

        Position referencePosition = nameExpr.getBegin().orElse(null);
        return method.findAll(VariableDeclarator.class).stream()
                .filter(variableDeclarator -> targetName.equals(variableDeclarator.getNameAsString()))
                .filter(variableDeclarator -> !isClassFieldDeclarator(variableDeclarator))
                .anyMatch(variableDeclarator -> isDeclaredBeforeReference(variableDeclarator, referencePosition));
    }

    private boolean isClassFieldDeclarator(VariableDeclarator variableDeclarator) {
        return variableDeclarator.getParentNode().stream().anyMatch(FieldDeclaration.class::isInstance);
    }

    private boolean isDeclaredBeforeReference(VariableDeclarator variableDeclarator, Position referencePosition) {
        if (referencePosition == null) {
            return true;
        }

        Position declarationPosition = variableDeclarator.getBegin().orElse(null);
        if (declarationPosition == null) {
            return true;
        }

        return declarationPosition.isBefore(referencePosition) || declarationPosition.equals(referencePosition);
    }

    private static Location toLocation(Node node) {
        int line = node.getBegin().map(position -> position.line).orElse(0);
        int column = node.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, node.toString());
    }
}
