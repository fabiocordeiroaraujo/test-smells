import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GeneralFixtureEmptySetup {

    private String state;

    @BeforeEach
    void setUp() {
    }

    @Test
    void testWithOwnState() {
        state = "inline";
        org.junit.jupiter.api.Assertions.assertEquals("inline", state);
    }
}
