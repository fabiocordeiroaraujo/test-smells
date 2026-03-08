package io.testsmell.rule.dependency;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.Location;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.AbstractSmellRule;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MysteryGuestRule extends AbstractSmellRule {

    private static final Set<String> EXTERNAL_RESOURCE_TYPES = Set.of(
            "File", "FileInputStream", "FileOutputStream", "FileReader", "FileWriter",
            "BufferedReader", "BufferedWriter", "PrintWriter", "Scanner",
            "RandomAccessFile", "FileChannel",
            "URL", "HttpURLConnection", "URLConnection",
            "DriverManager", "Connection", "Statement", "PreparedStatement", "ResultSet", "DataSource",
            "OkHttpClient", "HttpClient", "RestTemplate", "WebClient",
            "Socket", "ServerSocket"
    );

    private static final Set<String> FILES_METHOD_CALLS = Set.of(
            "readString", "readAllLines", "readAllBytes", "newInputStream", "newBufferedReader", "newBufferedWriter"
    );

    @Override
    public String getName() {
        return "MysteryGuest";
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

        Map<String, Location> findings = new LinkedHashMap<>();

        method.findAll(ObjectCreationExpr.class).stream()
                .filter(objectCreation -> EXTERNAL_RESOURCE_TYPES.contains(simpleName(objectCreation.getTypeAsString())))
                .forEach(objectCreation -> addLocation(findings, objectCreation));

        method.findAll(ClassOrInterfaceType.class).stream()
                .filter(type -> "DataSource".equals(simpleName(type.getNameWithScope())))
                .forEach(type -> addLocation(findings, type));

        method.findAll(MethodCallExpr.class).stream()
                .filter(this::isExternalMethodCall)
                .forEach(call -> addLocation(findings, call));

        int count = findings.size();
        SmellDetail detail = count > threshold(context)
                ? SmellDetail.detected(count, new ArrayList<>(findings.values()))
                : SmellDetail.none();

        return Map.of(getName(), detail);
    }

    private boolean isExternalMethodCall(MethodCallExpr call) {
        String methodName = call.getNameAsString();
        String scope = call.getScope().map(Expression::toString).orElse("");
        String scopeSimpleName = simpleName(scope);
        String normalizedScope = scope.toLowerCase(Locale.ROOT);

        if (("getenv".equals(methodName) || "getProperty".equals(methodName)) && "System".equals(scopeSimpleName)) {
            return true;
        }

        if ("getConnection".equals(methodName)
                && ("DriverManager".equals(scopeSimpleName)
                || "DataSource".equals(scopeSimpleName)
                || normalizedScope.contains("datasource"))) {
            return true;
        }

        if ("newHttpClient".equals(methodName) && "HttpClient".equals(scopeSimpleName)) {
            return true;
        }

        if (FILES_METHOD_CALLS.contains(methodName) && "Files".equals(scopeSimpleName)) {
            return true;
        }

        if ("get".equals(methodName) && "Paths".equals(scopeSimpleName)) {
            return true;
        }

        if ("of".equals(methodName) && "Path".equals(scopeSimpleName)) {
            return true;
        }

        return ("create".equals(methodName) || "builder".equals(methodName))
                && "WebClient".equals(scopeSimpleName);
    }

    private static void addLocation(Map<String, Location> findings, Node node) {
        int line = node.getBegin().map(position -> position.line).orElse(0);
        int column = node.getBegin().map(position -> position.column).orElse(0);
        String snippet = node.toString();
        findings.putIfAbsent(line + ":" + column + ":" + snippet, new Location(line, column, snippet));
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
