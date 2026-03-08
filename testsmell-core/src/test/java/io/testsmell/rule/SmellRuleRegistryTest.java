package io.testsmell.rule;

import io.testsmell.model.SmellCategory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SmellRuleRegistryTest {

    @Test
    void shouldRegisterAndRetrieveByName() {
        SmellRuleRegistry registry = new SmellRuleRegistry();
        SmellRule rule = new FakeRule("AssertionRoulette", SmellCategory.ASSERTION, true);

        registry.register(rule);

        assertThat(registry.getByName("assertion_roulette")).contains(rule);
    }

    @Test
    void shouldRejectDuplicateRuleNameAfterNormalization() {
        SmellRuleRegistry registry = new SmellRuleRegistry();
        registry.register(new FakeRule("Assertion Roulette", SmellCategory.ASSERTION, true));

        assertThatThrownBy(() -> registry.register(new FakeRule("assertion_roulette", SmellCategory.ASSERTION, true)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldFilterRulesByCategory() {
        SmellRuleRegistry registry = new SmellRuleRegistry();
        SmellRule assertionRule = new FakeRule("AssertionRoulette", SmellCategory.ASSERTION, true);
        SmellRule designRule = new FakeRule("DefaultTest", SmellCategory.DESIGN, false);

        registry.register(assertionRule).register(designRule);

        assertThat(registry.getByCategory(SmellCategory.ASSERTION)).containsExactly(assertionRule);
    }

    @Test
    void shouldExposeReadOnlyAllRulesList() {
        SmellRuleRegistry registry = new SmellRuleRegistry();
        registry.register(new FakeRule("AssertionRoulette", SmellCategory.ASSERTION, true));

        List<SmellRule> all = registry.getAll();

        assertThatThrownBy(() -> all.add(new FakeRule("Other", SmellCategory.ASSERTION, true)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldReturnSameInstanceOnRegisterDefaults() {
        SmellRuleRegistry registry = new SmellRuleRegistry();

        SmellRuleRegistry returned = registry.registerDefaults();

        assertThat(returned).isSameAs(registry);
    }

    @Test
    void shouldRegisterExactlyTwentyOneDefaultRulesWithoutDuplicates() {
        SmellRuleRegistry registry = new SmellRuleRegistry();

        registry.registerDefaults();

        assertThat(registry.getAll()).hasSize(21);
        assertThat(registry.getAll())
                .extracting(SmellRule::getName)
                .doesNotHaveDuplicates();

        assertThat(registry.getByName("AssertionRoulette")).isPresent();
        assertThat(registry.getByName("ConditionalTestLogic")).isPresent();
        assertThat(registry.getByName("EagerTest")).isPresent();
        assertThat(registry.getByName("DependentTest")).isPresent();
        assertThat(registry.getByName("DuplicateAssert")).isPresent();
        assertThat(registry.getByName("ConstructorInitialization")).isPresent();
        assertThat(registry.getByName("DefaultTest")).isPresent();
        assertThat(registry.getByName("EmptyTest")).isPresent();
        assertThat(registry.getByName("GeneralFixture")).isPresent();
        assertThat(registry.getByName("IgnoredTest")).isPresent();
        assertThat(registry.getByName("LazyTest")).isPresent();
        assertThat(registry.getByName("ExceptionHandling")).isPresent();
        assertThat(registry.getByName("MagicNumberTest")).isPresent();
        assertThat(registry.getByName("MysteryGuest")).isPresent();
        assertThat(registry.getByName("RedundantAssertion")).isPresent();
        assertThat(registry.getByName("ResourceOptimism")).isPresent();
        assertThat(registry.getByName("PrintStatement")).isPresent();
        assertThat(registry.getByName("SensitiveEquality")).isPresent();
        assertThat(registry.getByName("SleepyTest")).isPresent();
        assertThat(registry.getByName("UnknownTest")).isPresent();
        assertThat(registry.getByName("VerboseTest")).isPresent();
    }

    @Test
    void shouldReturnDefaultsGroupedByCategory() {
        SmellRuleRegistry registry = new SmellRuleRegistry();

        registry.registerDefaults();

        assertThat(registry.getByCategory(SmellCategory.ASSERTION)).hasSize(4);
        assertThat(registry.getByCategory(SmellCategory.COMPLEXITY)).hasSize(4);
        assertThat(registry.getByCategory(SmellCategory.DEPENDENCY)).hasSize(4);
        assertThat(registry.getByCategory(SmellCategory.DESIGN)).hasSize(6);
        assertThat(registry.getByCategory(SmellCategory.OUTPUT))
                .extracting(SmellRule::getName)
                .containsExactlyInAnyOrder("PrintStatement", "SensitiveEquality");
        assertThat(registry.getByCategory(SmellCategory.SEMANTIC)).hasSize(1);
    }

    private static final class FakeRule extends AbstractSmellRule {
        private final String name;
        private final SmellCategory category;
        private final boolean methodLevel;

        private FakeRule(String name, SmellCategory category, boolean methodLevel) {
            this.name = name;
            this.category = category;
            this.methodLevel = methodLevel;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public SmellCategory getCategory() {
            return category;
        }

        @Override
        public boolean isMethodLevel() {
            return methodLevel;
        }
    }
}
