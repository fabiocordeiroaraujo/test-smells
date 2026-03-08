package fixtures.junit4;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class UnknownTest_smelly {

    @Test
    public void noAssertionTest() {
        int value = 10;
        int result = value + 1;
    }

    @Test
    public void assertionTest() {
        assertTrue(true);
    }

    @Test
    public void failOnlyTest() {
        fail();
    }

    @Test
    public void assertThrowsTest() {
        assertThrows(IllegalStateException.class, () -> {
            throw new IllegalStateException("boom");
        });
    }

    @Test
    public void assertThatThrownByOnlyTest() {
        assertThatThrownBy(() -> {
            throw new IllegalArgumentException("boom");
        });
    }

    public void helperMethodWithoutTestAnnotation() {
        int value = 0;
        value++;
    }
}
