package fixtures.junit5;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

class SleepyTest_smelly {

    @Test
    void withThreadSleep() throws Exception {
        Thread.sleep(10);
    }

    @Test
    void withTimeUnitSleep() throws Exception {
        TimeUnit.MILLISECONDS.sleep(10);
    }

    @Test
    void withDurationSleep() throws Exception {
        Thread.sleep(Duration.ofMillis(10));
    }

    @Test
    void withAwaitility() {
        Awaitility.await().until(() -> true);
    }
}
