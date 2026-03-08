package io.testsmell.rule;

import io.testsmell.model.SmellCategory;
import io.testsmell.rule.assertion.AssertionRouletteRule;
import io.testsmell.rule.assertion.DuplicateAssertRule;
import io.testsmell.rule.assertion.MagicNumberTestRule;
import io.testsmell.rule.assertion.RedundantAssertionRule;
import io.testsmell.rule.complexity.ConditionalTestLogicRule;
import io.testsmell.rule.complexity.EagerTestRule;
import io.testsmell.rule.complexity.ExceptionHandlingRule;
import io.testsmell.rule.complexity.VerboseTestRule;
import io.testsmell.rule.dependency.DependentTestRule;
import io.testsmell.rule.dependency.MysteryGuestRule;
import io.testsmell.rule.dependency.ResourceOptimismRule;
import io.testsmell.rule.dependency.SleepyTestRule;
import io.testsmell.rule.design.ConstructorInitializationRule;
import io.testsmell.rule.design.DefaultTestRule;
import io.testsmell.rule.design.EmptyTestRule;
import io.testsmell.rule.design.GeneralFixtureRule;
import io.testsmell.rule.design.IgnoredTestRule;
import io.testsmell.rule.design.LazyTestRule;
import io.testsmell.rule.output.PrintStatementRule;
import io.testsmell.rule.output.SensitiveEqualityRule;
import io.testsmell.rule.semantic.UnknownTestRule;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class SmellRuleRegistry {

    private final Map<String, SmellRule> rulesByName = new LinkedHashMap<>();

    public SmellRuleRegistry register(SmellRule rule) {
        Objects.requireNonNull(rule, "rule is required");
        String key = normalize(rule.getName());
        if (key.isBlank()) {
            throw new IllegalArgumentException("Rule name cannot be blank");
        }
        if (rulesByName.containsKey(key)) {
            throw new IllegalArgumentException("Rule already registered: " + rule.getName());
        }
        rulesByName.put(key, rule);
        return this;
    }

    public List<SmellRule> getAll() {
        return List.copyOf(rulesByName.values());
    }

    public Optional<SmellRule> getByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(rulesByName.get(normalize(name)));
    }

    public List<SmellRule> getByCategory(SmellCategory category) {
        Objects.requireNonNull(category, "category is required");
        return rulesByName.values().stream()
                .filter(rule -> rule.getCategory() == category)
                .toList();
    }

    public SmellRuleRegistry registerDefaults() {
        register(new AssertionRouletteRule());
        register(new DuplicateAssertRule());
        register(new MagicNumberTestRule());
        register(new RedundantAssertionRule());

        register(new ConditionalTestLogicRule());
        register(new VerboseTestRule());
        register(new EagerTestRule());

        register(new DependentTestRule());
        register(new MysteryGuestRule());
        register(new ResourceOptimismRule());
        register(new SleepyTestRule());

        register(new ConstructorInitializationRule());
        register(new DefaultTestRule());
        register(new EmptyTestRule());
        register(new GeneralFixtureRule());
        register(new IgnoredTestRule());
        register(new LazyTestRule());

        register(new PrintStatementRule());
        register(new SensitiveEqualityRule());

        register(new UnknownTestRule());
        register(new ExceptionHandlingRule());

        return this;
    }

    private static String normalize(String name) {
        return name.replaceAll("[^a-zA-Z0-9]", "").toLowerCase(Locale.ROOT);
    }
}
