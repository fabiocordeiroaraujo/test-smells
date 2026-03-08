package io.testsmell.framework;

import com.github.javaparser.ast.body.MethodDeclaration;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class CompositeTestFrameworkAdapter implements TestFrameworkAdapter {

    private final List<TestFrameworkAdapter> adapters;

    public CompositeTestFrameworkAdapter(Collection<? extends TestFrameworkAdapter> adapters) {
        Objects.requireNonNull(adapters, "adapters must not be null");
        if (adapters.isEmpty()) {
            throw new IllegalArgumentException("adapters must not be empty");
        }
        this.adapters = List.copyOf(adapters);
    }

    @Override
    public boolean isTestMethod(MethodDeclaration methodDeclaration) {
        return adapters.stream().anyMatch(adapter -> adapter.isTestMethod(methodDeclaration));
    }

    @Override
    public boolean isSetupMethod(MethodDeclaration methodDeclaration) {
        return adapters.stream().anyMatch(adapter -> adapter.isSetupMethod(methodDeclaration));
    }

    @Override
    public boolean isTeardownMethod(MethodDeclaration methodDeclaration) {
        return adapters.stream().anyMatch(adapter -> adapter.isTeardownMethod(methodDeclaration));
    }

    @Override
    public boolean isIgnoredMethod(MethodDeclaration methodDeclaration) {
        return adapters.stream().anyMatch(adapter -> adapter.isIgnoredMethod(methodDeclaration));
    }

    @Override
    public boolean isClassSetup(MethodDeclaration methodDeclaration) {
        return adapters.stream().anyMatch(adapter -> adapter.isClassSetup(methodDeclaration));
    }

    @Override
    public boolean isClassTeardown(MethodDeclaration methodDeclaration) {
        return adapters.stream().anyMatch(adapter -> adapter.isClassTeardown(methodDeclaration));
    }

    @Override
    public Set<String> getAssertionClassNames() {
        Set<String> assertionClassNames = new LinkedHashSet<>();
        for (TestFrameworkAdapter adapter : adapters) {
            assertionClassNames.addAll(adapter.getAssertionClassNames());
        }
        return Set.copyOf(assertionClassNames);
    }

    @Override
    public TestFramework getFramework() {
        return TestFramework.UNKNOWN;
    }
}
