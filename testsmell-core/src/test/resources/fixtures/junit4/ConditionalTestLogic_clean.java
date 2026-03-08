package fixtures.junit4;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ConditionalTestLogic_clean {

    @Test
    public void simpleAssertionOnly() {
        int value = 2;
        int result = value + 2;
        assertEquals(4, result);
    }
}
