package io.testsmell.rule.dependency;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ResourceOptimismRule extends AbstractSmellRule {

    private static final Set<String> FILE_CHECK_METHODS = Set.of("exists", "isFile", "isDirectory");
    private static final Set<String> NIO_CHECK_METHODS = Set.of("exists", "isRegularFile", "isDirectory");

    @Override
    public String getName() {
        return "ResourceOptimism";
    }

    @Override
    public SmellCategory getCategory() {
        return SmellCategory.DEPENDENCY;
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

        List<Location> resourceAccesses = new ArrayList<>();

        method.findAll(ObjectCreationExpr.class).stream()
                .filter(objectCreation -> "File".equals(simpleName(objectCreation.getTypeAsString())))
                .map(ResourceOptimismRule::toLocation)
                .forEach(resourceAccesses::add);

        method.findAll(MethodCallExpr.class).stream()
                .filter(ResourceOptimismRule::isPathCreationCall)
                .map(ResourceOptimismRule::toLocation)
                .forEach(resourceAccesses::add);

        boolean hasExistenceCheck = method.findAll(MethodCallExpr.class).stream()
                .anyMatch(ResourceOptimismRule::isExistenceCheck);

        int count = hasExistenceCheck ? 0 : resourceAccesses.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, resourceAccesses)
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private static boolean isPathCreationCall(MethodCallExpr call) {
        String methodName = call.getNameAsString();
        String scopeSimpleName = simpleName(call.getScope().map(Expression::toString).orElse(""));

        return ("of".equals(methodName) && "Path".equals(scopeSimpleName))
                || ("get".equals(methodName) && "Paths".equals(scopeSimpleName));
    }

    private static boolean isExistenceCheck(MethodCallExpr call) {
        String methodName = call.getNameAsString();
        String scopeSimpleName = simpleName(call.getScope().map(Expression::toString).orElse(""));

        if (FILE_CHECK_METHODS.contains(methodName) && call.getScope().isPresent()) {
            return true;
        }

        return NIO_CHECK_METHODS.contains(methodName) && "Files".equals(scopeSimpleName);
    }

    private static Location toLocation(Node node) {
        int line = node.getBegin().map(position -> position.line).orElse(0);
        int column = node.getBegin().map(position -> position.column).orElse(0);
        return new Location(line, column, node.toString());
    }

    private static String simpleName(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }

        String normalizedName = name.trim();
        int genericStart = normalizedName.indexOf('<');
        if (genericStart >= 0) {
            normalizedName = normalizedName.substring(0, genericStart);
        }

        int separator = normalizedName.lastIndexOf('.');
        return separator < 0 ? normalizedName : normalizedName.substring(separator + 1);
    }
}
