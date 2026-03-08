package fixtures.junit5;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ResourceOptimism_smelly {

    @Test
    void fileWithoutCheck() {
        File file = new File("input.txt");
        assertNotNull(file.getPath());
    }

    @Test
    void pathWithoutCheck() {
        Path path = Path.of("input.txt");
        assertNotNull(path.toString());
    }

    @Test
    void pathsGetWithoutCheck() {
        Path path = Paths.get("input.txt");
        assertNotNull(path.toString());
    }
}
