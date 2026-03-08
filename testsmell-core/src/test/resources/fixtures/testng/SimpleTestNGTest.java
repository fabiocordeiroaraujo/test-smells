package fixtures.testng;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

public class SimpleTestNGTest {

    @BeforeMethod
    void setUp() {
    }

    @Test
    void shouldRun() {
    }

    @Test(enabled = false)
    void disabledTest() {
    }
}
