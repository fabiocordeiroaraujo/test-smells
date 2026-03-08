package fixtures.junit4;

import org.junit.Test;

import static org.junit.Assert.fail;

public class ExceptionHandling_smelly {

    @Test
    public void tryCatchInsideTest() {
        try {
            risky();
            fail("should throw");
        } catch (Exception ignored) {
        }
    }

    @Test
    public void throwsClauseTest() throws Exception {
        risky();
    }

    @Test
    public void combinationTryCatchAndThrows() throws Exception {
        try {
            risky();
        } catch (Exception ignored) {
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void expectedExceptionAnnotation() {
        throw new IllegalArgumentException("boom");
    }

    private void risky() throws Exception {
        throw new Exception("boom");
    }
}
