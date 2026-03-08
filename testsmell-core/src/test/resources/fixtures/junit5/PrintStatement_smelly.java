package fixtures.junit5;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class PrintStatement_smelly {

    private static final Logger logger = LoggerFactory.getLogger(PrintStatement_smelly.class);

    @Test
    void withPrintln() {
        System.out.println("debug");
    }

    @Test
    void withPrint() {
        System.out.print("debug");
    }

    @Test
    void withPrintf() {
        System.out.printf("value=%d", 10);
    }

    @Test
    void withFormat() {
        System.out.format("value=%s", "ok");
    }

    @Test
    void withSystemErr() {
        System.err.println("boom");
    }

    @Test
    void withLoggerInfo() {
        logger.info("debug info");
    }

    @Test
    void withLoggerDebug() {
        logger.debug("debug trace");
    }

    void helperWithPrint() {
        System.out.println("helper");
    }
}