package fixtures.junit4;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DuplicateAssert_smelly {

    @Test
    public void withoutDuplicates() {
        assertEquals(1, 1);
        assertTrue(2 > 1);
        assertThat(3).isEqualTo(3);
    }

    @Test
    public void oneDuplicate() {
        int value = 4;
        assertEquals(value, 4);
        assertEquals(value, 4);
    }

    @Test
    public void multipleDuplicates() {
        assertTrue(true);
        assertTrue(true);
        assertTrue(true);
    }

    @Test
    public void assertJDuplicate() {
        assertThat(42).isEqualTo(42);
        assertThat(42).isEqualTo(42);
    }
}
