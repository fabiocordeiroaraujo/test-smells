package io.testsmell.cli;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class ListTestsCommandTest {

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
    void listTestsInPlainFormatReturnsSuccess() throws Exception {
        Path projectDir = CliTestSupport.createProjectWithTest(tempDir, "PlainListTest");

        int exitCode = commandLine.execute("list-tests", projectDir.toString());

        assertThat(exitCode).isEqualTo(ExitCodes.SUCCESS);
        assertThat(stdoutString()).contains("PlainListTest.java");
    }

    @Test
    void listTestsInJsonFormatReturnsSuccess() throws Exception {
        Path projectDir = CliTestSupport.createProjectWithTest(tempDir, "JsonListTest");

        int exitCode = commandLine.execute("list-tests", projectDir.toString(), "--format", "json");

        assertThat(exitCode).isEqualTo(ExitCodes.SUCCESS);
        assertThat(stdoutString()).contains("[");
        assertThat(stdoutString()).contains("JsonListTest.java");
    }

    @Test
    void listTestsWithoutMatchesReturnsNoTestsFound() throws Exception {
        Path projectDir = CliTestSupport.createProjectWithoutTests(tempDir);

        int exitCode = commandLine.execute("list-tests", projectDir.toString());

        assertThat(exitCode).isEqualTo(ExitCodes.NO_TESTS_FOUND);
        assertThat(stderrString()).contains("No test files were found");
    }

    private String stdoutString() {
        return stdout.toString(StandardCharsets.UTF_8);
    }

    private String stderrString() {
        return stderr.toString(StandardCharsets.UTF_8);
    }
}
