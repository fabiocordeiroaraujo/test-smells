package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MagicNumber_smelly {

    private static final int EXPECTED = 99;

    @Test
    void intLiteral() {
        int result = 42;
        assertEquals(42, result);
    }

    @Test
    void doubleLiteral() {
        double result = 3.14;
        assertEquals(3.14, result, 0.001);
    }

    @Test
    void commonNumbersOnly() {
        int status = 0;
        assertEquals(0, status);
        assertEquals(1, 1);
        assertEquals(-1, -1);
    }

    @Test
    void mixedWithConstant() {
        int result = EXPECTED;
        assertEquals(EXPECTED, result);
        assertEquals(7, result);
    }
}
