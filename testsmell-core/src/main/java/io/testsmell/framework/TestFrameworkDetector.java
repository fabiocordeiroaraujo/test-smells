package io.testsmell.framework;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class TestFrameworkDetector {

    private static final TestFrameworkAdapter JUNIT4_ADAPTER = new JUnit4Adapter();
    private static final TestFrameworkAdapter JUNIT5_ADAPTER = new JUnit5Adapter();
    private static final TestFrameworkAdapter TESTNG_ADAPTER = new TestNGAdapter();
    private static final TestFrameworkAdapter UNKNOWN_ADAPTER = new UnknownTestFrameworkAdapter();

    public List<TestFramework> detect(CompilationUnit compilationUnit) {
        Objects.requireNonNull(compilationUnit, "compilationUnit must not be null");

        Set<String> imports = compilationUnit.getImports().stream()
                .map(ImportDeclaration::getNameAsString)
                .collect(Collectors.toSet());

        List<TestFramework> frameworks = new ArrayList<>();

        if (imports.stream().anyMatch(importName -> importName.startsWith("org.junit.jupiter"))) {
            frameworks.add(TestFramework.JUNIT5);
        }
        if (imports.stream().anyMatch(importName -> importName.startsWith("org.junit.")
                && !importName.startsWith("org.junit.jupiter"))) {
            frameworks.add(TestFramework.JUNIT4);
        }
        if (imports.stream().anyMatch(importName -> importName.startsWith("org.testng"))) {
            frameworks.add(TestFramework.TESTNG);
        }

        return frameworks.isEmpty() ? List.of(TestFramework.UNKNOWN) : List.copyOf(frameworks);
    }

    public TestFrameworkAdapter getAdapter(CompilationUnit compilationUnit) {
        List<TestFramework> frameworks = detect(compilationUnit).stream()
                .filter(framework -> framework != TestFramework.UNKNOWN)
                .toList();

        if (frameworks.isEmpty()) {
            return UNKNOWN_ADAPTER;
        }

        if (frameworks.size() == 1) {
            return adapterFor(frameworks.get(0));
        }

        List<TestFrameworkAdapter> adapters = frameworks.stream()
                .map(this::adapterFor)
                .toList();

        return new CompositeTestFrameworkAdapter(adapters);
    }

    private TestFrameworkAdapter adapterFor(TestFramework framework) {
        return switch (framework) {
            case JUNIT4 -> JUNIT4_ADAPTER;
            case JUNIT5 -> JUNIT5_ADAPTER;
            case TESTNG -> TESTNG_ADAPTER;
            case UNKNOWN -> UNKNOWN_ADAPTER;
        };
    }

    private static final class UnknownTestFrameworkAdapter implements TestFrameworkAdapter {

        @Override
        public boolean isTestMethod(com.github.javaparser.ast.body.MethodDeclaration methodDeclaration) {
            return false;
        }

        @Override
        public boolean isSetupMethod(com.github.javaparser.ast.body.MethodDeclaration methodDeclaration) {
            return false;
        }

        @Override
        public boolean isTeardownMethod(com.github.javaparser.ast.body.MethodDeclaration methodDeclaration) {
            return false;
        }

        @Override
        public boolean isIgnoredMethod(com.github.javaparser.ast.body.MethodDeclaration methodDeclaration) {
            return false;
        }

        @Override
        public boolean isClassSetup(com.github.javaparser.ast.body.MethodDeclaration methodDeclaration) {
            return false;
        }

        @Override
        public boolean isClassTeardown(com.github.javaparser.ast.body.MethodDeclaration methodDeclaration) {
            return false;
        }

        @Override
        public Set<String> getAssertionClassNames() {
            return Set.of();
        }

        @Override
        public TestFramework getFramework() {
            return TestFramework.UNKNOWN;
        }
    }
}
