package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DuplicateAssert_clean {

    @Test
    void uniqueAssertions() {
        assertEquals(1, 1);
        assertEquals(2, 2);
        assertTrue(3 > 2);
        assertThat(10).isEqualTo(10);
        assertThat(11).isEqualTo(11);
    }
}
