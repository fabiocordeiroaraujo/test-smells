package fixtures.junit5;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MysteryGuest_clean {

    @Test
    void usesInlineData() {
        String payload = "inline-value";
        assertEquals("inline-value", payload);
    }

    @Test
    void usesCollectionData() {
        List<String> items = List.of("one", "two");
        assertEquals(2, items.size());
    }

    @Test
    void androidTypeShouldNotCount() {
        SQLiteOpenHelper helper = new SQLiteOpenHelper();
        assertNotNull(helper);
    }

    private static final class SQLiteOpenHelper {
    }
}
