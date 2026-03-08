package fixtures.junit5;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceOptimism_clean {

    @Test
    void fileWithExistsCheck() {
        File file = new File("input.txt");
        assertFalse(file.exists());
    }

    @Test
    void fileWithIsFileCheck() {
        File file = new File("input.txt");
        assertFalse(file.isFile());
    }

    @Test
    void pathWithFilesExistsCheck() {
        Path path = Path.of("input.txt");
        assertFalse(Files.exists(path));
    }

    @Test
    void pathWithFilesIsRegularFileCheck() {
        Path path = Path.of("input.txt");
        assertFalse(Files.isRegularFile(path));
    }

    @Test
    void noResourceUsage() {
        assertTrue(true);
    }
}
