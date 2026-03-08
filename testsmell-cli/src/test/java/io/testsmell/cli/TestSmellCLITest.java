package io.testsmell.cli;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TestSmellCLITest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String CSV_METHOD_HEADER =
            "project,file,class,method,AssertionRoulette,DuplicateAssert,EagerTest,EmptyTest,ExceptionHandling,GeneralFixture,IgnoredTest,MagicNumberTest,MysteryGuest,RedundantAssertion,SensitiveEquality,VerboseTest";

    private static final String LEGACY_HEADER =
            "App,TestClass,TestFilePath,ProductionFilePath,RelativeTestFilePath,RelativeProductionFilePath,NumberOfMethods,Assertion Roulette,Conditional Test Logic,Constructor Initialization,Default Test,EmptyTest,Exception Catching Throwing,General Fixture,Mystery Guest,Print Statement,Redundant Assertion,Sensitive Equality,Verbose Test,Sleepy Test,Eager Test,Lazy Test,Duplicate Assert,Unknown Test,IgnoredTest,Resource Optimism,Magic Number Test,Dependent Test";

    @TempDir
    Path tempDir;

    @Test
    void analyzeShouldGenerateValidJsonOnStdout() throws Exception {
        Path project = createProjectWithTest("JsonSchemaTest");

        ExecutionResult result = execute("analyze", project.toString());

        assertThat(result.exitCode()).isEqualTo(ExitCodes.SUCCESS);
        JsonNode json = OBJECT_MAPPER.readTree(result.stdout());
        assertThat(json.has("projectName")).isTrue();
        assertThat(json.has("timestamp")).isTrue();
        assertThat(json.has("thresholdUsed")).isTrue();
        assertThat(json.has("metadata")).isTrue();
        assertThat(json.has("classes")).isTrue();
        assertThat(json.get("classes").isArray()).isTrue();
        assertThat(json.get("classes").size()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void analyzeCompactShouldGenerateSingleLineJson() {
        Path project = createProjectWithTest("CompactJsonTest");

        ExecutionResult result = execute("analyze", project.toString(), "--compact");

        assertThat(result.exitCode()).isEqualTo(ExitCodes.SUCCESS);
        assertThat(result.stdout().trim()).startsWith("{").endsWith("}");
        assertThat(result.stdout()).doesNotContain(System.lineSeparator() + "  \"");
    }

    @Test
    void analyzeCsvMethodGranularityShouldUseExpectedHeader() {
        Path project = createProjectWithTest("CsvMethodTest");

        ExecutionResult result = execute("analyze", project.toString(), "--format", "csv");

        assertThat(result.exitCode()).isEqualTo(ExitCodes.SUCCESS);
        List<String> lines = result.stdout().lines().toList();
        assertThat(lines).isNotEmpty();
        assertThat(lines.get(0)).isEqualTo(CSV_METHOD_HEADER);
        assertThat(lines).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void analyzeCsvClassGranularityShouldLeaveMethodColumnBlank() {
        Path project = createProjectWithTest("CsvClassTest");

        ExecutionResult result = execute("analyze", project.toString(), "--format", "csv", "--granularity", "class");

        assertThat(result.exitCode()).isEqualTo(ExitCodes.SUCCESS);
        List<String> lines = result.stdout().lines().toList();
        assertThat(lines).hasSizeGreaterThanOrEqualTo(2);

        List<String> row = CsvSupport.parseLine(lines.get(1));
        assertThat(row).hasSize(16);
        assertThat(row.get(3)).isEmpty();
    }

    @Test
    void analyzeShouldReturnExitCode2WhenNoTestsFound() throws Exception {
        Path emptyProject = Files.createDirectories(tempDir.resolve("empty-project"));

        ExecutionResult result = execute("analyze", emptyProject.toString());

        assertThat(result.exitCode()).isEqualTo(ExitCodes.NO_TESTS_FOUND);
        assertThat(result.stderr()).contains("No test");
    }

    @Test
    void analyzeShouldReturnExitCode1ForInvalidPath() {
        Path missing = tempDir.resolve("does-not-exist");

        ExecutionResult result = execute("analyze", missing.toString());

        assertThat(result.exitCode()).isEqualTo(ExitCodes.ERROR);
        assertThat(result.stderr()).contains("does not exist");
    }

    @Test
    void listTestsShouldOutputPlainPaths() throws Exception {
        Path project = createProjectWithTest("ListPlainOneTest");
        writeTestFile(project, "ListPlainTwoTest", "assertTrue(2 > 1);");

        ExecutionResult result = execute("list-tests", project.toString());

        assertThat(result.exitCode()).isEqualTo(ExitCodes.SUCCESS);
        List<String> lines = result.stdout().lines().toList();
        assertThat(lines).hasSize(2);
        assertThat(lines.get(0)).endsWith("ListPlainOneTest.java");
        assertThat(lines.get(1)).endsWith("ListPlainTwoTest.java");
    }

    @Test
    void listTestsShouldOutputJsonArray() throws Exception {
        Path project = createProjectWithTest("ListJsonTest");

        ExecutionResult result = execute("list-tests", project.toString(), "--format", "json");

        assertThat(result.exitCode()).isEqualTo(ExitCodes.SUCCESS);
        JsonNode node = OBJECT_MAPPER.readTree(result.stdout());
        assertThat(node.isArray()).isTrue();
        assertThat(node.size()).isEqualTo(1);
        assertThat(node.get(0).asText()).endsWith("ListJsonTest.java");
    }

    @Test
    void listTestsShouldReturnExitCode2WhenNoTestsFound() throws Exception {
        Path emptyProject = Files.createDirectories(tempDir.resolve("empty-list-tests"));

        ExecutionResult result = execute("list-tests", emptyProject.toString());

        assertThat(result.exitCode()).isEqualTo(ExitCodes.NO_TESTS_FOUND);
        assertThat(result.stderr()).contains("No test files were found");
    }

    @Test
    void legacyShouldGenerateV22CompatibleCsv() throws Exception {
        Path project = createProjectWithTest("LegacyInputTest");
        Path production = writeProductionFile(project, "LegacyInput", "class LegacyInput { int sum(int a, int b) { return a + b; } }");

        Path inputCsv = tempDir.resolve("legacy-input.csv");
        Path outputCsv = tempDir.resolve("legacy-output.csv");

        String csv = String.join(
                System.lineSeparator(),
                "appName,pathToTestFile,pathToProductionFile",
                "sample-app," + project.resolve("src/test/java/com/acme/LegacyInputTest.java") + "," + production
        ) + System.lineSeparator();

        Files.writeString(inputCsv, csv);

        ExecutionResult result = execute("legacy", inputCsv.toString(), "--output", outputCsv.toString());

        assertThat(result.exitCode()).isEqualTo(ExitCodes.SUCCESS);
        assertThat(outputCsv).exists();

        List<String> lines = Files.readAllLines(outputCsv);
        assertThat(lines).isNotEmpty();
        assertThat(lines.get(0)).isEqualTo(LEGACY_HEADER);
        assertThat(CsvSupport.parseLine(lines.get(1))).hasSize(28);
    }

    @Test
    void legacyShouldReturnExitCode1WhenInputCsvDoesNotExist() {
        Path missingCsv = tempDir.resolve("missing.csv");
        Path outputCsv = tempDir.resolve("legacy-output.csv");

        ExecutionResult result = execute("legacy", missingCsv.toString(), "--output", outputCsv.toString());

        assertThat(result.exitCode()).isEqualTo(ExitCodes.ERROR);
        assertThat(result.stderr()).contains("Input CSV does not exist");
    }

    @Test
    void rootHelpShouldListAllSubcommands() {
        ExecutionResult result = execute("--help");

        assertThat(result.exitCode()).isEqualTo(ExitCodes.SUCCESS);
        assertThat(result.stdout()).contains("analyze");
        assertThat(result.stdout()).contains("list-tests");
        assertThat(result.stdout()).contains("legacy");
    }

    @Test
    void rootVersionShouldContainExpectedVersion() {
        ExecutionResult result = execute("--version");

        assertThat(result.exitCode()).isEqualTo(ExitCodes.SUCCESS);
        assertThat(result.stdout()).contains("3.0.0");
    }

    private ExecutionResult execute(String... args) {
        StringWriter stdout = new StringWriter();
        StringWriter stderr = new StringWriter();

        CommandLine commandLine = new CommandLine(new TestSmellCLI());
        commandLine.setOut(new PrintWriter(stdout, true));
        commandLine.setErr(new PrintWriter(stderr, true));

        int exitCode = commandLine.execute(args);
        return new ExecutionResult(exitCode, stdout.toString(), stderr.toString());
    }

    private Path createProjectWithTest(String className) {
        Path project = tempDir.resolve("project-" + className.toLowerCase());
        writeTestFile(project, className, "assertTrue(true);");
        return project;
    }

    private Path writeTestFile(Path project, String className, String body) {
        Path testFile = project.resolve("src/test/java/com/acme/" + className + ".java");
        writeFile(testFile, """
                package com.acme;

                import org.junit.jupiter.api.Test;
                import static org.junit.jupiter.api.Assertions.assertTrue;

                class %s {
                    @Test
                    void shouldRun() {
                        %s
                    }
                }
                """.formatted(className, body));
        return testFile;
    }

    private Path writeProductionFile(Path project, String className, String content) {
        Path productionFile = project.resolve("src/main/java/com/acme/" + className + ".java");
        writeFile(productionFile, content);
        return productionFile;
    }

    private void writeFile(Path path, String content) {
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, content);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to write test fixture file: " + path, exception);
        }
    }

    private record ExecutionResult(int exitCode, String stdout, String stderr) {
    }
}
