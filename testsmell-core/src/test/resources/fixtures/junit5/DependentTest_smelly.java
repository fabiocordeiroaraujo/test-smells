package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DependentTest_smelly {

    @Test
    void testA() {
        assertTrue(true);
    }

    @Test
    void testB() {
        testA();
    }

    @Test
    void testC() {
        testB();
    }

    @Test
    void testHelperOnly() {
        helper();
    }

    @Test
    void testDoubleDependency() {
        testA();
        testB();
    }

    @Test
    void testSelfRecursion() {
        if (false) {
            testSelfRecursion();
        }
    }

    private void helper() {
        assertTrue(true);
    }
}
