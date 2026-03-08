package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SensitiveEquality_clean {

    @Test
    void withoutToStringInAssertion() {
        String value = "42";
        assertEquals("42", value);
        assertThat(value).isEqualTo("42");
    }

    @Test
    void toStringOutsideAssertion() {
        Object value = 42;
        String text = value.toString();
        assertEquals("42", text);
    }
}