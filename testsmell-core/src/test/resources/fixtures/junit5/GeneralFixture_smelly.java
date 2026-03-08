import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GeneralFixtureSmelly {

    private String account;
    private String service;
    @SuppressWarnings("unused")
    private String audit;

    @BeforeEach
    void setUp() {
        account = "acc";
        this.service = "svc";
        this.audit = "audit";
    }

    @Test
    void usesAccountAndService() {
        org.junit.jupiter.api.Assertions.assertEquals("acc", account);
        org.junit.jupiter.api.Assertions.assertEquals("svc", service);
    }

    @Test
    void usesOnlyAccount() {
        org.junit.jupiter.api.Assertions.assertEquals("acc", account);
    }
}
