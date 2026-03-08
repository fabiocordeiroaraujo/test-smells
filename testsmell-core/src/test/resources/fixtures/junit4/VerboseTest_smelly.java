package fixtures.junit4;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class VerboseTest_smelly {

    @Test
    public void oneStatement() {
        assertTrue(true);
    }

    @Test
    public void fiveStatements() {
        int value = 0;
        value++;
        value++;
        value++;
        assertEquals(3, value);
    }

    @Test
    public void thirteenStatements() {
        int value = 0;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        assertEquals(12, value);
    }

    @Test
    public void twentyStatements() {
        int value = 0;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        value++;
        assertEquals(18, value);
    }
}
