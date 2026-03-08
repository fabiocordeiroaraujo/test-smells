package fixtures.junit5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VerboseTest_clean {

    @Test
    void fiveStatements() {
        int value = 1;
        int result = value + 1;
        result++;
        result--;
        assertEquals(2, result);
    }
}
