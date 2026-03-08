package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DuplicateAssert_smelly {

    @Test
    void withoutDuplicates() {
        assertEquals(1, 1);
        assertTrue(2 > 1);
        assertThat(3).isEqualTo(3);
    }

    @Test
    void oneDuplicate() {
        int value = 4;
        assertEquals(value, 4);
        assertEquals(value, 4);
    }

    @Test
    void multipleDuplicates() {
        assertTrue(true);
        assertTrue(true);
        assertTrue(true);
    }

    @Test
    void assertJDuplicate() {
        assertThat(42).isEqualTo(42);
        assertThat(42).isEqualTo(42);
    }
}
