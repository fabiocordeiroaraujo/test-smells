package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedundantAssertion_clean {

    @Test
    void validAssertionsOnly() {
        int expected = 10;
        int actual = 11;
        boolean condition = actual > expected;

        assertEquals(expected, actual - 1);
        assertTrue(condition);
        assertFalse(actual < expected);
        assertThat(actual).isEqualTo(expected + 1);
    }
}
