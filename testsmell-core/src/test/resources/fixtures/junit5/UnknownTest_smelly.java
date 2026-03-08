package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class UnknownTest_smelly {

    @Test
    void noAssertionTest() {
        int value = 10;
        int result = value + 1;
    }

    @Test
    void assertionTest() {
        assertTrue(true);
    }

    @Test
    void failOnlyTest() {
        fail();
    }

    @Test
    void assertThrowsTest() {
        assertThrows(IllegalStateException.class, () -> {
            throw new IllegalStateException("boom");
        });
    }

    @Test
    void assertThatThrownByOnlyTest() {
        assertThatThrownBy(() -> {
            throw new IllegalArgumentException("boom");
        });
    }

    void helperMethodWithoutTestAnnotation() {
        int value = 0;
        value++;
    }
}
