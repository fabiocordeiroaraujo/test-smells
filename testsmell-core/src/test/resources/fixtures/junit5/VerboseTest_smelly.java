package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerboseTest_smelly {

    @Test
    void oneStatement() {
        assertTrue(true);
    }

    @Test
    void fiveStatements() {
        int value = 0;
        value++;
        value++;
        value++;
        assertEquals(3, value);
    }

    @Test
    void thirteenStatements() {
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
    void twentyStatements() {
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
