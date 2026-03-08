import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GeneralFixtureClean {

    private String account;
    private String service;

    @BeforeEach
    void setUp() {
        this.account = "acc";
        this.service = "svc";
    }

    @Test
    void testOneUsesAllFields() {
        org.junit.jupiter.api.Assertions.assertEquals("acc", account);
        org.junit.jupiter.api.Assertions.assertEquals("svc", service);
    }

    @Test
    void testTwoUsesAllFields() {
        org.junit.jupiter.api.Assertions.assertTrue(account.startsWith("a"));
        org.junit.jupiter.api.Assertions.assertTrue(service.startsWith("s"));
    }
}
