package fixtures.junit4;

import org.junit.Test;

public class ExceptionHandling_clean {

    @Test(expected = IllegalArgumentException.class)
    public void expectedExceptionAnnotation() {
        throw new IllegalArgumentException("boom");
    }
}
