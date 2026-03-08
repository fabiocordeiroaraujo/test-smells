package fixtures.junit4;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RedundantAssertion_smelly {

    @Test
    public void literalEqualsLiteral() {
        assertEquals(true, true);
    }

    @Test
    public void assertTrueLiteral() {
        assertTrue(true);
    }

    @Test
    public void assertFalseLiteral() {
        assertFalse(false);
    }

    @Test
    public void assertJSameValue() {
        int value = 10;
        assertThat(value).isEqualTo(value);
    }

    @Test
    public void legitimateAssertion() {
        int value = 11;
        assertEquals(10, value);
    }
}
