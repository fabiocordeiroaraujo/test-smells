package fixtures.mixed;

import org.junit.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;

public class MixedFrameworkTest {

    @Test
    public void legacyJUnit4Test() {
    }

    @BeforeEach
    void setUp() {
    }

    @RepeatedTest(2)
    void modernJUnit5Test() {
    }
}
