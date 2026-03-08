package fixtures.junit5;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;

class SimpleJUnit5Test {

    @BeforeEach
    void setUp() {
    }

    @Disabled
    @Test
    void disabledTest() {
    }

    @ParameterizedTest
    void parameterizedTest() {
    }

    @RepeatedTest(3)
    void repeatedTest() {
    }
}
