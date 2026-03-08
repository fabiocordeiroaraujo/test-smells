package io.testsmell.rule.complexity;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.ast.stmt.TryStmt;
import com.github.javaparser.ast.type.ReferenceType;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ExceptionHandlingRule extends AbstractSmellRule {

    @Override
    public String getName() {
        return "ExceptionHandling";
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

        if (usesAssertThrows(method) || hasJUnit4ExpectedException(method)) {
            return Map.of(getName(), SmellDetail.none());
        }

        List<Location> locations = new ArrayList<>();

        method.findAll(TryStmt.class).stream()
                .map(ExceptionHandlingRule::toLocation)
                .forEach(locations::add);

        method.getThrownExceptions().stream()
                .map(ExceptionHandlingRule::toThrowsLocation)
                .forEach(locations::add);

        int count = locations.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, locations)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static boolean usesAssertThrows(MethodDeclaration method) {
        return method.findAll(MethodCallExpr.class).stream()
                .anyMatch(call -> "assertThrows".equals(call.getNameAsString()));
    }

    private static boolean hasJUnit4ExpectedException(MethodDeclaration method) {
        return method.getAnnotations().stream()
                .filter(ExceptionHandlingRule::isTestAnnotation)
                .filter(NormalAnnotationExpr.class::isInstance)
                .map(NormalAnnotationExpr.class::cast)
                .flatMap(annotation -> annotation.getPairs().stream())
                .anyMatch(pair -> "expected".equals(pair.getNameAsString()));
    }

    private static boolean isTestAnnotation(AnnotationExpr annotationExpr) {
        String name = annotationExpr.getNameAsString();
        int separator = name.lastIndexOf('.');
        String simpleName = separator < 0 ? name : name.substring(separator + 1);
        return "Test".equals(simpleName);
    }

    private static Location toLocation(TryStmt tryStmt) {
        int line = tryStmt.getBegin().map(position -> position.line).orElse(0);
        int column = tryStmt.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, tryStmt.toString());
    }

    private static Location toThrowsLocation(ReferenceType referenceType) {
        int line = referenceType.getBegin().map(position -> position.line).orElse(0);
        int column = referenceType.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, "throws " + referenceType);
    }
}
