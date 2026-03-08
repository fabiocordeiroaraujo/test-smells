package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MagicNumber_clean {

    private static final int EXPECTED = 42;
    private static final double DELTA = 0.001;

    @Test
    void usesConstantInAssertions() {
        int result = EXPECTED;
        assertEquals(EXPECTED, result);
    }

    @Test
    void usesConstantWithDelta() {
        double result = EXPECTED;
        assertEquals((double) EXPECTED, result, DELTA);
    }

    @Test
    void assertJWithConstant() {
        int total = EXPECTED;
        assertThat(total).isEqualTo(EXPECTED);
    }
}
