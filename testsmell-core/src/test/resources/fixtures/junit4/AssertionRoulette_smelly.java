package fixtures.junit4;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AssertionRoulette_smelly {

    @Test
    public void noAssertions() {
        int value = 10;
        int result = value + 1;
    }

    @Test
    public void oneWithoutMessage() {
        assertEquals(1, 1);
    }

    @Test
    public void twoWithoutMessage() {
        assertEquals(1, 1);
        assertTrue(2 > 1);
    }

    @Test
    public void fiveWithoutMessage() {
        assertEquals(1, 1);
        assertEquals(2, 2);
        assertTrue(3 > 2);
        assertFalse(false);
        assertThat(5).isEqualTo(5);
    }

    @Test
    public void assertJWithoutDescription() {
        assertThat(7).isEqualTo(7);
    }

    @Test
    public void mixedWithMessages() {
        assertEquals("should match", 1, 1);
        assertTrue("value should be true", true);
        assertEquals(2, 2);
        assertThat(10).as("context").isEqualTo(10);
    }
}
