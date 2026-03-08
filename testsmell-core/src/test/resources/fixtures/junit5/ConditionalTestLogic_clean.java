package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConditionalTestLogic_clean {

    @Test
    void simpleAssertionOnly() {
        int value = 2;
        int result = value + 2;
        assertEquals(4, result);
    }
}
