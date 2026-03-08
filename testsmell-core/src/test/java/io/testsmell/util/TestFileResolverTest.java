package io.testsmell.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class TestFileResolverTest {

    @TempDir
    Path tempDir;

    private final TestFileResolver resolver = new TestFileResolver();

    @Test
    void shouldFindSrcTestJavaDirectoryFirst() throws IOException {
        Path srcTestJava = Files.createDirectories(tempDir.resolve("src/test/java"));
        Files.createDirectories(tempDir.resolve("test"));

        Optional<Path> testDir = resolver.findTestDir(tempDir);

        assertThat(testDir).contains(srcTestJava);
    }

    @Test
    void shouldFallbackToSrcTestDirectory() throws IOException {
        Path srcTest = Files.createDirectories(tempDir.resolve("src/test"));

        Optional<Path> testDir = resolver.findTestDir(tempDir);

        assertThat(testDir).contains(srcTest);
    }

    @Test
    void shouldFallbackToTestDirectory() throws IOException {
        Path test = Files.createDirectories(tempDir.resolve("test"));

        Optional<Path> testDir = resolver.findTestDir(tempDir);

        assertThat(testDir).contains(test);
    }

    @Test
    void shouldReturnEmptyWhenNoTestDirectoryExists() {
        Optional<Path> testDir = resolver.findTestDir(tempDir);

        assertThat(testDir).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenFindingTestDirForNonExistingPath() {
        Optional<Path> testDir = resolver.findTestDir(tempDir.resolve("does-not-exist"));

        assertThat(testDir).isEmpty();
    }

    @Test
    void shouldRecognizeKnownTestFilePatterns() {
        assertThat(resolver.isTestFile(Path.of("FooTest.java"))).isTrue();
        assertThat(resolver.isTestFile(Path.of("FooTests.java"))).isTrue();
        assertThat(resolver.isTestFile(Path.of("FooIT.java"))).isTrue();
        assertThat(resolver.isTestFile(Path.of("FooSpec.java"))).isTrue();
        assertThat(resolver.isTestFile(Path.of("Foo.java"))).isFalse();
    }

    @Test
    void shouldReturnFalseWhenTestFilePathIsNull() {
        assertThat(resolver.isTestFile(null)).isFalse();
    }

    @Test
    void shouldFindTestFilesInResolvedTestDirectoryOnly() throws IOException {
        Path srcTestJava = Files.createDirectories(tempDir.resolve("src/test/java/acme"));
        Files.createFile(srcTestJava.resolve("BTest.java"));
        Files.createFile(srcTestJava.resolve("ATest.java"));
        Files.createFile(srcTestJava.resolve("Helper.java"));

        Path fallbackTest = Files.createDirectories(tempDir.resolve("test/acme"));
        Files.createFile(fallbackTest.resolve("ShouldNotBeListedTest.java"));

        List<Path> testFiles = resolver.findTestFiles(tempDir);

        assertThat(testFiles).extracting(path -> path.getFileName().toString())
                .containsExactly("ATest.java", "BTest.java");
    }

    @Test
    void shouldFindTestFilesFromProjectRootWhenNoKnownTestDirectoryExists() throws IOException {
        Files.createFile(tempDir.resolve("RootLevelTest.java"));

        List<Path> testFiles = resolver.findTestFiles(tempDir);

        assertThat(testFiles).extracting(path -> path.getFileName().toString())
                .containsExactly("RootLevelTest.java");
    }

    @Test
    void shouldReturnEmptyWhenFindingTestFilesInNonExistingRoot() {
        List<Path> testFiles = resolver.findTestFiles(tempDir.resolve("missing-root"));

        assertThat(testFiles).isEmpty();
    }

    @Test
    void shouldMapMavenTestFileToProductionFile() throws IOException {
        Path production = createFile("src/main/java/com/acme/Foo.java");
        Path testFile = createFile("src/test/java/com/acme/FooTest.java");

        Optional<Path> productionFile = resolver.findProductionFile(testFile, tempDir);

        assertThat(productionFile).contains(production);
    }

    @Test
    void shouldMapTestRootToProductionUsingRelativeFallback() throws IOException {
        Path production = createFile("src/main/java/com/acme/Fallback.java");
        Path testFile = createFile("test/com/acme/FallbackSpec.java");

        Optional<Path> productionFile = resolver.findProductionFile(testFile, tempDir);

        assertThat(productionFile).contains(production);
    }

    @Test
    void shouldMapTestsSuffixToProductionFile() throws IOException {
        Path production = createFile("src/main/java/com/acme/Bar.java");
        Path testFile = createFile("src/test/java/com/acme/BarTests.java");

        Optional<Path> productionFile = resolver.findProductionFile(testFile, tempDir);

        assertThat(productionFile).contains(production);
    }

    @Test
    void shouldMapITSuffixToProductionFile() throws IOException {
        Path production = createFile("src/main/java/com/acme/Baz.java");
        Path testFile = createFile("src/test/java/com/acme/BazIT.java");

        Optional<Path> productionFile = resolver.findProductionFile(testFile, tempDir);

        assertThat(productionFile).contains(production);
    }

    @Test
    void shouldReturnEmptyWhenProductionFileDoesNotExist() throws IOException {
        Path testFile = createFile("src/test/java/com/acme/MissingTest.java");

        Optional<Path> productionFile = resolver.findProductionFile(testFile, tempDir);

        assertThat(productionFile).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenFindProductionFileReceivesNullArguments() {
        assertThat(resolver.findProductionFile(null, tempDir)).isEmpty();
        assertThat(resolver.findProductionFile(Path.of("FooTest.java"), null)).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenPrivateListTestFilesHandlesIOException() throws Exception {
        Method listTestFiles = TestFileResolver.class.getDeclaredMethod("listTestFiles", Path.class);
        listTestFiles.setAccessible(true);

        @SuppressWarnings("unchecked")
        List<Path> result = (List<Path>) listTestFiles.invoke(resolver, tempDir.resolve("missing-dir"));

        assertThat(result).isEmpty();
    }

    @Test
    void shouldKeepPathUnchangedWhenPrivateStripSuffixReceivesNonTestFileName() throws Exception {
        Method stripTestSuffix = TestFileResolver.class.getDeclaredMethod("stripTestSuffix", Path.class);
        stripTestSuffix.setAccessible(true);

        Path result = (Path) stripTestSuffix.invoke(resolver, Path.of("Foo.java"));

        assertThat(result).isEqualTo(Path.of("Foo.java"));
    }

    @Test
    void shouldHandlePrivateStripSuffixWhenPathHasNoParent() throws Exception {
        Method stripTestSuffix = TestFileResolver.class.getDeclaredMethod("stripTestSuffix", Path.class);
        stripTestSuffix.setAccessible(true);

        Path result = (Path) stripTestSuffix.invoke(resolver, Path.of("FooTest.java"));

        assertThat(result).isEqualTo(Path.of("Foo.java"));
    }

    @Test
    void shouldHandlePrivateStripSuffixWhenPathHasNoFileName() throws Exception {
        Method stripTestSuffix = TestFileResolver.class.getDeclaredMethod("stripTestSuffix", Path.class);
        stripTestSuffix.setAccessible(true);

        Path result = (Path) stripTestSuffix.invoke(resolver, Path.of("/"));

        assertThat(result).isEqualTo(Path.of("/"));
    }

    private Path createFile(String relativePath) throws IOException {
        Path file = tempDir.resolve(relativePath);
        Files.createDirectories(file.getParent());
        return Files.createFile(file);
    }
}