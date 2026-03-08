import org.junit.jupiter.api.Test;

class GeneralFixtureNoSetup {

    private String state;

    @Test
    void testWithoutSetup() {
        state = "inline";
        org.junit.jupiter.api.Assertions.assertEquals("inline", state);
    }
}
