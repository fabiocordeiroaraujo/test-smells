import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GeneralFixtureScopeSmelly {

    private String service;

    @BeforeEach
    void setUp() {
        this.service = "setup-service";
    }

    @Test
    void usesShadowedLocalVariable() {
        String service = "local-service";
        org.junit.jupiter.api.Assertions.assertEquals("local-service", service);
    }
}
