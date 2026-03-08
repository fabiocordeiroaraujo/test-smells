package fixtures.junit4;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class VerboseTest_clean {

    @Test
    public void fiveStatements() {
        int value = 1;
        int result = value + 1;
        result++;
        result--;
        assertEquals(2, result);
    }
}
