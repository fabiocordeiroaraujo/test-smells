package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependentTest_clean {

    @Test
    void testA() {
        assertTrue(true);
    }

    @Test
    void testB() {
        helper();
    }

    @Test
    void testC() {
        assertEquals(2, 1 + 1);
    }

    private void helper() {
        assertTrue(true);
    }
}
