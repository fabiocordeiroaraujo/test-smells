import org.junit.Before;
import org.junit.Test;

public class ConstructorInitJUnit4CleanTest {

    private String state;

    @Before
    public void setUp() {
        this.state = "created-in-setup";
    }

    @Test
    public void shouldExecuteTest() {
        org.junit.Assert.assertNotNull(state);
    }
}
