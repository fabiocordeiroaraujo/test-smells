import org.junit.Test;

public class ConstructorInitJUnit4SmellyTest {

    private String state;

    public ConstructorInitJUnit4SmellyTest() {
        this.state = "created-in-constructor";
    }

    @Test
    public void shouldExecuteTest() {
        org.junit.Assert.assertNotNull(state);
    }
}
