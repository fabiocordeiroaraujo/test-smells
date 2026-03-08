package io.testsmell.util;

import com.github.javaparser.Position;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.EmptyStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.stmt.WhileStmt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class ASTUtils {

    private ASTUtils() {
    }

    public static int countStatements(MethodDeclaration methodDeclaration) {
        if (methodDeclaration == null || methodDeclaration.getBody().isEmpty()) {
            return 0;
        }

        return (int) methodDeclaration.getBody().orElseThrow().findAll(Statement.class).stream()
                .filter(ASTUtils::isExecutableStatement)
                .count();
    }

    public static boolean hasAnnotation(MethodDeclaration methodDeclaration, String... annotationNames) {
        if (methodDeclaration == null || annotationNames == null || annotationNames.length == 0) {
            return false;
        }

        Set<String> normalizedNames = Arrays.stream(annotationNames)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .flatMap(name -> Stream.of(name, toSimpleName(name)))
                .collect(Collectors.toSet());

        if (normalizedNames.isEmpty()) {
            return false;
        }

        return methodDeclaration.getAnnotations().stream()
                .map(annotationExpr -> annotationExpr.getNameAsString())
                .anyMatch(annotationName -> normalizedNames.contains(annotationName)
                        || normalizedNames.contains(toSimpleName(annotationName)));
    }

    public static List<MethodCallExpr> getMethodCalls(MethodDeclaration methodDeclaration) {
        if (methodDeclaration == null || methodDeclaration.getBody().isEmpty()) {
            return List.of();
        }

        return List.copyOf(methodDeclaration.getBody().orElseThrow().findAll(MethodCallExpr.class));
    }

    public static List<Expression> getFieldAccesses(MethodDeclaration methodDeclaration) {
        if (methodDeclaration == null || methodDeclaration.getBody().isEmpty()) {
            return List.of();
        }

        BlockStmt body = methodDeclaration.getBody().orElseThrow();
        List<Expression> accesses = new ArrayList<>();
        accesses.addAll(body.findAll(FieldAccessExpr.class));
        accesses.addAll(body.findAll(NameExpr.class));
        accesses.sort(byPosition());
        return List.copyOf(accesses);
    }

    public static boolean containsControlFlow(MethodDeclaration methodDeclaration) {
        return !getControlFlowNodes(methodDeclaration).isEmpty();
    }

    public static List<Node> getControlFlowNodes(MethodDeclaration methodDeclaration) {
        if (methodDeclaration == null || methodDeclaration.getBody().isEmpty()) {
            return List.of();
        }

        BlockStmt body = methodDeclaration.getBody().orElseThrow();
        List<Node> controlFlowNodes = new ArrayList<>();
        controlFlowNodes.addAll(body.findAll(IfStmt.class));
        controlFlowNodes.addAll(body.findAll(ForStmt.class));
        controlFlowNodes.addAll(body.findAll(ForEachStmt.class));
        controlFlowNodes.addAll(body.findAll(WhileStmt.class));
        controlFlowNodes.addAll(body.findAll(DoStmt.class));
        controlFlowNodes.addAll(body.findAll(SwitchStmt.class));
        controlFlowNodes.addAll(body.findAll(ConditionalExpr.class));

        controlFlowNodes.sort(Comparator
                .comparingInt((Node node) -> positionLine(node.getBegin().orElse(null)))
                .thenComparingInt(node -> positionColumn(node.getBegin().orElse(null))));

        return List.copyOf(controlFlowNodes);
    }

    public static List<MethodCallExpr> extractProductionMethodCalls(
            MethodDeclaration methodDeclaration,
            CompilationUnit productionUnit
    ) {
        if (methodDeclaration == null || productionUnit == null) {
            return List.of();
        }

        Set<String> productionMethods = productionUnit.findAll(MethodDeclaration.class).stream()
                .map(MethodDeclaration::getNameAsString)
                .collect(Collectors.toSet());

        if (productionMethods.isEmpty()) {
            return List.of();
        }

        return getMethodCalls(methodDeclaration).stream()
                .filter(call -> productionMethods.contains(call.getNameAsString()))
                .toList();
    }

    private static boolean isExecutableStatement(Statement statement) {
        return !(statement instanceof BlockStmt) && !(statement instanceof EmptyStmt);
    }

    private static Comparator<Expression> byPosition() {
        return Comparator
                .comparingInt((Expression expression) -> positionLine(expression.getBegin().orElse(null)))
                .thenComparingInt(expression -> positionColumn(expression.getBegin().orElse(null)));
    }

    private static int positionLine(Position position) {
        return position == null ? Integer.MAX_VALUE : position.line;
    }

    private static int positionColumn(Position position) {
        return position == null ? Integer.MAX_VALUE : position.column;
    }

    private static String toSimpleName(String name) {
        int separator = name.lastIndexOf('.');
        return separator < 0 ? name : name.substring(separator + 1);
    }
}