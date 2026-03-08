package fixtures.junit4;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MagicNumber_smelly {

    private static final int EXPECTED = 99;

    @Test
    public void intLiteral() {
        int result = 42;
        assertEquals(42, result);
    }

    @Test
    public void doubleLiteral() {
        double result = 3.14;
        assertEquals(3.14, result, 0.001);
    }

    @Test
    public void commonNumbersOnly() {
        int status = 0;
        assertEquals(0, status);
        assertEquals(1, 1);
        assertEquals(-1, -1);
    }

    @Test
    public void mixedWithConstant() {
        int result = EXPECTED;
        assertEquals(EXPECTED, result);
        assertEquals(7, result);
    }
}
