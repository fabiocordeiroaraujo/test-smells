package io.testsmell.cli;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LegacyCommandTest {

    @TempDir
    Path tempDir;

    private ByteArrayOutputStream stdout;
    private ByteArrayOutputStream stderr;
    private CommandLine commandLine;

    @BeforeEach
    void setUp() {
        stdout = new ByteArrayOutputStream();
        stderr = new ByteArrayOutputStream();
        commandLine = CliTestSupport.newCommandLine(stdout, stderr);
    }

    @Test
    void legacyCommandGeneratesV22CompatibleCsv() throws Exception {
        Path projectDir = CliTestSupport.createProjectWithTest(tempDir, "LegacySampleTest");
        Path testFile = projectDir.resolve("src/test/java/com/acme/LegacySampleTest.java");
        Path productionFile = projectDir.resolve("src/main/java/com/acme/LegacySample.java");

        Path inputCsv = tempDir.resolve("legacy-input.csv");
        Files.writeString(inputCsv, """
                appName,pathToTestFile,pathToProductionFile
                sample-app,%s,%s
                """.formatted(testFile, productionFile));

        Path outputCsv = tempDir.resolve("legacy-output.csv");

        int exitCode = commandLine.execute("legacy", inputCsv.toString(), "--output", outputCsv.toString());

        assertThat(exitCode).isEqualTo(ExitCodes.SUCCESS);
        assertThat(Files.exists(outputCsv)).isTrue();

        List<String> lines = Files.readAllLines(outputCsv, StandardCharsets.UTF_8);
        assertThat(lines).hasSize(2);

        List<String> headerColumns = CsvSupport.parseLine(lines.get(0));
        assertThat(headerColumns).hasSize(28);
        assertThat(headerColumns).contains("Assertion Roulette", "EmptyTest", "IgnoredTest");

        List<String> rowColumns = CsvSupport.parseLine(lines.get(1));
        assertThat(rowColumns.get(0)).isEqualTo("sample-app");
        assertThat(rowColumns.get(1)).isEqualTo("LegacySampleTest.java");
    }

    @Test
    void legacyCommandWithHeaderOnlyInputReturnsNoTestsFound() throws Exception {
        Path inputCsv = tempDir.resolve("legacy-empty.csv");
        Files.writeString(inputCsv, "appName,pathToTestFile,pathToProductionFile\n");

        Path outputCsv = tempDir.resolve("legacy-empty-output.csv");

        int exitCode = commandLine.execute("legacy", inputCsv.toString(), "--output", outputCsv.toString());

        assertThat(exitCode).isEqualTo(ExitCodes.NO_TESTS_FOUND);
        assertThat(stderrString()).contains("No legacy input rows were found");
    }

    @Test
    void legacyCommandWithMissingTestFileReturnsError() throws Exception {
        Path inputCsv = tempDir.resolve("legacy-missing.csv");
        Files.writeString(inputCsv, """
                appName,pathToTestFile,pathToProductionFile
                app,/tmp/does-not-exist/TestFoo.java,/tmp/does-not-exist/Foo.java
                """);

        Path outputCsv = tempDir.resolve("legacy-missing-output.csv");

        int exitCode = commandLine.execute("legacy", inputCsv.toString(), "--output", outputCsv.toString());

        assertThat(exitCode).isEqualTo(ExitCodes.ERROR);
        assertThat(stderrString()).contains("non-existing test file");
    }

    private String stderrString() {
        return stderr.toString(StandardCharsets.UTF_8);
    }
}
