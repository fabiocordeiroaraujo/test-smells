package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedundantAssertion_smelly {

    @Test
    void literalEqualsLiteral() {
        assertEquals(true, true);
    }

    @Test
    void assertTrueLiteral() {
        assertTrue(true);
    }

    @Test
    void assertFalseLiteral() {
        assertFalse(false);
    }

    @Test
    void assertJSameValue() {
        int value = 10;
        assertThat(value).isEqualTo(value);
    }

    @Test
    void legitimateAssertion() {
        int value = 11;
        assertEquals(10, value);
    }
}
