import org.junit.jupiter.api.Test;

class ConstructorInitSmellyTest {

    private String state;

    ConstructorInitSmellyTest() {
        this.state = "created-in-constructor";
    }

    @Test
    void shouldExecuteTest() {
        org.junit.jupiter.api.Assertions.assertNotNull(state);
    }
}
