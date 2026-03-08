package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConditionalTestLogic_smelly {

    @Test
    void ifControlFlow() {
        int value = 10;
        if (value > 0) {
            value++;
        }
        assertEquals(11, value);
    }

    @Test
    void forControlFlow() {
        int sum = 0;
        for (int i = 0; i < 3; i++) {
            sum += i;
        }
        assertEquals(3, sum);
    }

    @Test
    void switchControlFlow() {
        int input = 2;
        String result;
        switch (input) {
            case 1 -> result = "one";
            case 2 -> result = "two";
            default -> result = "other";
        }
        assertEquals("two", result);
    }

    @Test
    void whileAndDoControlFlow() {
        int count = 0;
        while (count < 1) {
            count++;
        }
        do {
            count++;
        } while (count < 2);
        assertEquals(2, count);
    }

    @Test
    void ternaryControlFlow() {
        int value = 5;
        int result = value > 0 ? 1 : -1;
        assertEquals(1, result);
    }

    @Test
    void cleanMethod() {
        assertTrue(true);
    }
}
