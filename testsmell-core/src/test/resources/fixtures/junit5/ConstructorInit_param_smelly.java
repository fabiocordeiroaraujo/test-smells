import org.junit.jupiter.api.Test;

class ConstructorInitParamSmellyTest {

    ConstructorInitParamSmellyTest(String source) {
        org.junit.jupiter.api.Assertions.assertNotNull(source);
    }

    @Test
    void shouldExecuteTest() {
        org.junit.jupiter.api.Assertions.assertTrue(true);
    }
}
