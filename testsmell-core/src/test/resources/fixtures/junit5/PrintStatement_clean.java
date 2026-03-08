package fixtures.junit5;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class PrintStatement_clean {

    private static final Logger logger = LoggerFactory.getLogger(PrintStatement_clean.class);

    @Test
    void withoutPrint() {
        int value = 1 + 1;
        value++;
    }

    @Test
    void loggerOnly() {
        logger.info("should not be detected by default");
    }
}