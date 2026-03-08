package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssertionRoulette_smelly {

    @Test
    void noAssertions() {
        int value = 10;
        int result = value + 1;
    }

    @Test
    void oneWithoutMessage() {
        assertEquals(1, 1);
    }

    @Test
    void twoWithoutMessage() {
        assertEquals(1, 1);
        assertTrue(2 > 1);
    }

    @Test
    void fiveWithoutMessage() {
        assertEquals(1, 1);
        assertEquals(2, 2);
        assertTrue(3 > 2);
        assertFalse(false);
        assertThat(5).isEqualTo(5);
    }

    @Test
    void assertJWithoutDescription() {
        assertThat(7).isEqualTo(7);
    }

    @Test
    void mixedWithMessages() {
        assertEquals(1, 1, "should match");
        assertTrue(true, "value should be true");
        assertEquals(2, 2);
        assertThat(10).as("context").isEqualTo(10);
    }
}
