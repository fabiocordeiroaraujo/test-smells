package fixtures.junit5;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SleepyTest_clean {

    @Test
    void withAwaitilityStaticImport() {
        await().until(() -> true);
    }

    @Test
    void withAwaitilityQualified() {
        Awaitility.await().until(() -> true);
    }

    @Test
    void withoutSleep() {
        assertTrue(true);
    }
}
