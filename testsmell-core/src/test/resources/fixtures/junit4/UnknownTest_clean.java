package fixtures.junit4;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class UnknownTest_clean {

    @Test
    public void hasStandardAssertion() {
        assertTrue(true);
    }

    @Test
    public void hasAssertThrowsAssertion() {
        assertThrows(IllegalStateException.class, () -> {
            throw new IllegalStateException("boom");
        });
    }

    @Test
    public void hasAssertJThrownByAssertion() {
        assertThatThrownBy(() -> {
            throw new IllegalArgumentException("boom");
        }).isInstanceOf(IllegalArgumentException.class);
    }
}
