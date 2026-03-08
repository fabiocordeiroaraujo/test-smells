package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnknownTest_clean {

    @Test
    void hasStandardAssertion() {
        assertTrue(true);
    }

    @Test
    void hasAssertThrowsAssertion() {
        assertThrows(IllegalStateException.class, () -> {
            throw new IllegalStateException("boom");
        });
    }

    @Test
    void hasAssertJThrownByAssertion() {
        assertThatThrownBy(() -> {
            throw new IllegalArgumentException("boom");
        }).isInstanceOf(IllegalArgumentException.class);
    }
}
