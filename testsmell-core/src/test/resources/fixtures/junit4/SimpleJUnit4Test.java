package fixtures.junit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;

public class SimpleJUnit4Test {

    @Before
    public void setUp() {
    }

    @After
    public void tearDown() {
    }

    @Ignore
    @Test
    public void ignoredTest() {
    }

    @Test
    public void shouldRun() {
    }
}
