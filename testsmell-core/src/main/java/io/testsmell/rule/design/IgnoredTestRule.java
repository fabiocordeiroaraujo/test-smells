package io.testsmell.rule.design;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.framework.TestFrameworkAdapter;
import io.testsmell.framework.TestFrameworkDetector;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class IgnoredTestRule extends AbstractSmellRule {

    private static final Set<String> IGNORED_ANNOTATIONS = Set.of("Ignore", "Disabled");
    private static final TestFrameworkDetector FRAMEWORK_DETECTOR = new TestFrameworkDetector();

    @Override
    public String getName() {
        return "IgnoredTest";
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
            return Map.of();
        }

        TestFrameworkAdapter adapter = context == null || context.testUnit() == null
            ? null
                : FRAMEWORK_DETECTOR.getAdapter(context.testUnit());

        Map<String, SmellDetail> ignoredMethods = new LinkedHashMap<>();
        int threshold = threshold(context);

        for (MethodDeclaration method : clazz.getMethods()) {
            if (!isIgnoredMethod(method, adapter)) {
                continue;
            }

            if (1 > threshold) {
                ignoredMethods.put(method.getNameAsString(), SmellDetail.detected(1, java.util.List.of(toLocation(method))));
            }
        }

        return ignoredMethods;
    }

    private boolean isIgnoredMethod(MethodDeclaration methodDeclaration, TestFrameworkAdapter adapter) {
        return (adapter != null && adapter.isIgnoredMethod(methodDeclaration))
                || hasIgnoredAnnotation(methodDeclaration)
                || hasTestNgDisabledFlag(methodDeclaration);
    }

    private boolean hasIgnoredAnnotation(MethodDeclaration methodDeclaration) {
        return methodDeclaration.getAnnotations().stream()
                .map(annotationExpr -> annotationExpr.getNameAsString())
                .map(name -> {
                    int separator = name.lastIndexOf('.');
                    return separator < 0 ? name : name.substring(separator + 1);
                })
                .anyMatch(IGNORED_ANNOTATIONS::contains);
    }

    private boolean hasTestNgDisabledFlag(MethodDeclaration methodDeclaration) {
        return methodDeclaration.getAnnotations().stream()
                .filter(this::isTestAnnotation)
                .filter(NormalAnnotationExpr.class::isInstance)
                .map(NormalAnnotationExpr.class::cast)
                .flatMap(annotation -> annotation.getPairs().stream())
                .filter(pair -> "enabled".equals(pair.getNameAsString()))
                .map(pair -> pair.getValue())
                .anyMatch(this::isFalseLiteral);
    }

    private boolean isTestAnnotation(AnnotationExpr annotationExpr) {
        String name = annotationExpr.getNameAsString();
        int separator = name.lastIndexOf('.');
        String annotationName = separator < 0 ? name : name.substring(separator + 1);
        return "Test".equals(annotationName);
    }

    private boolean isFalseLiteral(Expression expression) {
        if (expression.isBooleanLiteralExpr()) {
            return !expression.asBooleanLiteralExpr().getValue();
        }
        return "false".equalsIgnoreCase(expression.toString().trim());
    }

    private static Location toLocation(MethodDeclaration methodDeclaration) {
        int line = methodDeclaration.getBegin().map(position -> position.line).orElse(0);
        int column = methodDeclaration.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, methodDeclaration.getDeclarationAsString(false, false, false));
    }
}
