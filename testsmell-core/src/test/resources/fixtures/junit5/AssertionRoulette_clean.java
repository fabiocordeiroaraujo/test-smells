package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssertionRoulette_clean {

    @Test
    void allWithMessages() {
        assertEquals(1, 1, "must match");
        assertTrue(true, "must be true");
        assertFalse(false, "must be false");
        assertThat(5).as("assertj context").isEqualTo(5);
    }
}
