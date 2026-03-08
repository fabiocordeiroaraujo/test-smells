package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SensitiveEquality_smelly {

    @Test
    void withAssertEqualsToString() {
        Object value = 42;
        assertEquals("42", value.toString());
    }

    @Test
    void withAssertThatToString() {
        Object value = 42;
        assertThat(value.toString()).isEqualTo("42");
    }

    @Test
    void withIsEqualToArgumentToString() {
        Object value = 42;
        assertThat(value).isEqualTo(value.toString());
    }
}