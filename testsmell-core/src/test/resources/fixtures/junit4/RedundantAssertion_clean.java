package fixtures.junit4;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RedundantAssertion_clean {

    @Test
    public void validAssertionsOnly() {
        int expected = 10;
        int actual = 11;
        boolean condition = actual > expected;

        assertEquals(expected, actual - 1);
        assertTrue(condition);
        assertFalse(actual < expected);
        assertThat(actual).isEqualTo(expected + 1);
    }
}
