import org.junit.Ignore;
import org.junit.Test;
import org.junit.jupiter.api.Disabled;

public class IgnoredTestSmelly {

    @Ignore
    @Test
    public void legacyIgnored() {
        org.junit.Assert.assertTrue(true);
    }

    @Disabled
    @org.junit.jupiter.api.Test
    void modernDisabled() {
        org.junit.jupiter.api.Assertions.assertTrue(true);
    }

    @Test
    public void activeLegacyTest() {
        org.junit.Assert.assertTrue(true);
    }
}
