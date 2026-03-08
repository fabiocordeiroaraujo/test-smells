import org.testng.annotations.Test;

public class IgnoredTestSmellyTestNG {

    @Test(enabled = false)
    public void disabledTestNgMethod() {
    }

    @Test
    public void activeTestNgMethod() {
        org.testng.Assert.assertTrue(true);
    }
}
