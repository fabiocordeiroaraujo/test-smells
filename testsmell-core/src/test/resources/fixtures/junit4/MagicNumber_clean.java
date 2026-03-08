package fixtures.junit4;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;

public class MagicNumber_clean {

    private static final int EXPECTED = 42;
    private static final double DELTA = 0.001;

    @Test
    public void usesConstantInAssertions() {
        int result = EXPECTED;
        assertEquals(EXPECTED, result);
    }

    @Test
    public void usesConstantWithDelta() {
        double result = EXPECTED;
        assertEquals((double) EXPECTED, result, DELTA);
    }

    @Test
    public void assertJWithConstant() {
        int total = EXPECTED;
        assertThat(total).isEqualTo(EXPECTED);
    }
}
