package io.testsmell.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import io.testsmell.util.TestFileResolver;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;

@Command(
        name = "list-tests",
        description = "List test files detected under a project directory",
        mixinStandardHelpOptions = true,
        exitCodeOnInvalidInput = ExitCodes.ERROR,
        exitCodeOnExecutionException = ExitCodes.ERROR
)
final class ListTestsCommand implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    @Parameters(index = "0", paramLabel = "PROJECT_DIR", description = "Project root directory")
    private Path projectDirectory;

    @Option(names = "--format", defaultValue = "plain", description = "Output format: plain | json")
    private String format;

    @Override
    public Integer call() {
        PrintWriter out = spec.commandLine().getOut();
        PrintWriter err = spec.commandLine().getErr();

        try {
            Path normalizedProjectDirectory = validateDirectory(projectDirectory);
            String normalizedFormat = normalizeFormat(format);

            List<Path> testFiles = new TestFileResolver().findTestFiles(normalizedProjectDirectory).stream()
                    .map(path -> path.toAbsolutePath().normalize())
                    .toList();

            if ("json".equals(normalizedFormat)) {
                writeJson(out, testFiles.stream().map(Path::toString).toList());
            } else {
                writePlain(out, testFiles);
            }

            if (testFiles.isEmpty()) {
                err.println("No test files were found.");
                err.flush();
                return ExitCodes.NO_TESTS_FOUND;
            }

            return ExitCodes.SUCCESS;
        } catch (IllegalArgumentException exception) {
            err.println(exception.getMessage());
            err.flush();
            return ExitCodes.ERROR;
        } catch (Exception exception) {
            err.println("Error while listing test files: " + safeMessage(exception));
            err.flush();
            return ExitCodes.ERROR;
        }
    }

    private static Path validateDirectory(Path rawDirectory) {
        if (rawDirectory == null) {
            throw new IllegalArgumentException("Project directory is required.");
        }

        Path directory = rawDirectory.toAbsolutePath().normalize();
        if (!Files.exists(directory)) {
            throw new IllegalArgumentException("Project directory does not exist: " + directory);
        }

        if (!Files.isDirectory(directory)) {
            throw new IllegalArgumentException("Project directory must be a directory: " + directory);
        }

        return directory;
    }

    private static String normalizeFormat(String rawFormat) {
        String normalized = rawFormat == null ? "plain" : rawFormat.trim().toLowerCase(Locale.ROOT);
        if ("plain".equals(normalized) || "json".equals(normalized)) {
            return normalized;
        }

        throw new IllegalArgumentException(
                "Invalid value for --format: '" + rawFormat + "'. Supported values: plain, json");
    }

    private static void writePlain(PrintWriter out, List<Path> testFiles) {
        for (Path testFile : testFiles) {
            out.println(testFile);
        }
        out.flush();
    }

    private static void writeJson(PrintWriter out, List<String> paths) throws Exception {
        ObjectWriter writer = new ObjectMapper().writerWithDefaultPrettyPrinter();
        out.print(writer.writeValueAsString(paths));
        out.println();
        out.flush();
    }

    private static String safeMessage(Throwable throwable) {
        String message = throwable.getMessage();
        if (message == null || message.isBlank()) {
            return throwable.getClass().getSimpleName();
        }
        return message;
    }
}
