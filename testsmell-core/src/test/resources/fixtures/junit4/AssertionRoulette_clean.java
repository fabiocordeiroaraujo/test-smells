package fixtures.junit4;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AssertionRoulette_clean {

    @Test
    public void allWithMessages() {
        assertEquals("must match", 1, 1);
        assertTrue("must be true", true);
        assertFalse("must be false", false);
        assertThat(5).as("assertj context").isEqualTo(5);
    }
}
