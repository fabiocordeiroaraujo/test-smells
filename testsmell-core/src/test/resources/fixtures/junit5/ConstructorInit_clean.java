import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConstructorInitCleanTest {

    private String state;

    @BeforeEach
    void setUp() {
        this.state = "created-in-setup";
    }

    @Test
    void shouldExecuteTest() {
        org.junit.jupiter.api.Assertions.assertNotNull(state);
    }
}
