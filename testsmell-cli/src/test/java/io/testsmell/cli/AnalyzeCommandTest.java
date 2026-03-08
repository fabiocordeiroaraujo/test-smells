package io.testsmell.cli;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class AnalyzeCommandTest {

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
    void analyzeDirectoryAsJsonReturnsSuccess() throws Exception {
        Path projectDir = CliTestSupport.createProjectWithTest(tempDir, "SampleTest");

        int exitCode = commandLine.execute("analyze", projectDir.toString());

        assertThat(exitCode).isEqualTo(ExitCodes.SUCCESS);
        assertThat(stdoutString()).contains("\"projectName\"");
        assertThat(stdoutString()).contains("\"classes\"");
    }

    @Test
    void analyzeDirectoryAsCsvUsesPocHeaderOrder() throws Exception {
        Path projectDir = CliTestSupport.createProjectWithTest(tempDir, "CsvSampleTest");

        int exitCode = commandLine.execute("analyze", projectDir.toString(), "--format", "csv");

        assertThat(exitCode).isEqualTo(ExitCodes.SUCCESS);
        assertThat(stdoutString())
                .startsWith("project,file,class,method,AssertionRoulette,DuplicateAssert,EagerTest,EmptyTest,ExceptionHandling,GeneralFixture,IgnoredTest,MagicNumberTest,MysteryGuest,RedundantAssertion,SensitiveEquality,VerboseTest");
    }

    @Test
    void analyzeClassGranularityJsonAggregatesAtClassLevel() throws Exception {
        Path projectDir = CliTestSupport.createProjectWithTest(tempDir, "ClassGranularityTest");

        int exitCode = commandLine.execute(
                "analyze",
                projectDir.toString(),
                "--granularity",
                "class",
                "--format",
                "json"
        );

        assertThat(exitCode).isEqualTo(ExitCodes.SUCCESS);
        assertThat(stdoutString()).contains("\"smells\"");
        assertThat(stdoutString()).doesNotContain("\"methods\"");
    }

    @Test
    void analyzeWithOutputFileWritesFileAndKeepsStdoutEmpty() throws Exception {
        Path projectDir = CliTestSupport.createProjectWithTest(tempDir, "OutputFileTest");
        Path outputFile = tempDir.resolve("output").resolve("analysis.json");

        int exitCode = commandLine.execute(
                "analyze",
                projectDir.toString(),
                "--output",
                outputFile.toString()
        );

        assertThat(exitCode).isEqualTo(ExitCodes.SUCCESS);
        assertThat(stdoutString()).isBlank();
        assertThat(Files.exists(outputFile)).isTrue();
        assertThat(Files.readString(outputFile)).contains("\"classes\"");
        assertThat(stderrString()).contains("[");
    }

    @Test
    void analyzeWithUnknownRuleReturnsError() throws Exception {
        Path projectDir = CliTestSupport.createProjectWithTest(tempDir, "UnknownRuleTest");

        int exitCode = commandLine.execute(
                "analyze",
                projectDir.toString(),
                "--rules",
                "RuleThatDoesNotExist"
        );

        assertThat(exitCode).isEqualTo(ExitCodes.ERROR);
        assertThat(stderrString()).contains("Unknown rule");
    }

    @Test
    void analyzeDirectoryWithoutTestsReturnsNoTestsFound() throws Exception {
        Path projectDir = CliTestSupport.createProjectWithoutTests(tempDir);

        int exitCode = commandLine.execute("analyze", projectDir.toString());

        assertThat(exitCode).isEqualTo(ExitCodes.NO_TESTS_FOUND);
        assertThat(stderrString()).contains("No test files");
    }

    private String stdoutString() {
        return stdout.toString(StandardCharsets.UTF_8);
    }

    private String stderrString() {
        return stderr.toString(StandardCharsets.UTF_8);
    }
}
