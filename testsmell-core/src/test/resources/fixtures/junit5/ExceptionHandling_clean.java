package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class ExceptionHandling_clean {

    @Test
    void assertThrowsAlternative() {
        assertThrows(IllegalStateException.class, this::stateful);
    }

    private void stateful() {
        throw new IllegalStateException("boom");
    }
}
