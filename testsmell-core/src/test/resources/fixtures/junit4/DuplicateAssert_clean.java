package fixtures.junit4;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DuplicateAssert_clean {

    @Test
    public void uniqueAssertions() {
        assertEquals(1, 1);
        assertEquals(2, 2);
        assertTrue(3 > 2);
        assertThat(10).isEqualTo(10);
        assertThat(11).isEqualTo(11);
    }
}
