package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

class ExceptionHandling_smelly {

    @Test
    void tryCatchInsideTest() {
        try {
            risky();
            fail("should throw");
        } catch (Exception ignored) {
        }
    }

    @Test
    void throwsClauseTest() throws Exception {
        risky();
    }

    @Test
    void combinationTryCatchAndThrows() throws Exception {
        try {
            risky();
        } catch (Exception ignored) {
        }
    }

    @Test
    void assertThrowsAlternative() {
        assertThrows(IllegalStateException.class, this::stateful);
    }

    private void risky() throws Exception {
        throw new Exception("boom");
    }

    private void stateful() {
        throw new IllegalStateException("boom");
    }
}
