package io.testsmell.cli;

import io.testsmell.core.Analyzer;
import io.testsmell.core.AnalyzerBuilder;
import io.testsmell.model.AnalysisResult;
import io.testsmell.threshold.ThresholdStrategy;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

@Command(
        name = "legacy",
        description = "Legacy v2.2 compatibility mode: reads input CSV and generates v2.2 output CSV",
        mixinStandardHelpOptions = true,
        exitCodeOnInvalidInput = ExitCodes.ERROR,
        exitCodeOnExecutionException = ExitCodes.ERROR
)
final class LegacyCommand implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    @Parameters(index = "0", paramLabel = "INPUT_CSV", description = "Input CSV: app,testFilePath,productionFilePath")
    private Path inputCsv;

    @Option(names = {"-o", "--output"}, required = true, description = "Output CSV file")
    private Path output;

    @Option(names = {"-t", "--threshold"}, defaultValue = "default",
            description = "Threshold strategy: default | spadini | <yaml-file>")
    private String threshold;

    @Option(names = {"-e", "--encoding"}, defaultValue = "UTF-8",
            description = "Input source encoding (default: ${DEFAULT-VALUE})")
    private String encoding;

    @Option(names = {"-v", "--verbose"}, description = "Enable verbose logging")
    private boolean verbose;

    @Override
    public Integer call() {
        PrintWriter err = spec.commandLine().getErr();

        try {
            Path normalizedInputCsv = validateInputCsv(inputCsv);
            Path normalizedOutput = validateOutputCsv(output);
            Charset charset = Charset.forName(encoding);
            ThresholdStrategy thresholdStrategy = ThresholdStrategyResolver.resolve(threshold);

            LegacyCsvAdapter adapter = new LegacyCsvAdapter();
            List<LegacyCsvAdapter.LegacyInputRow> inputRows = adapter.readInput(normalizedInputCsv);
            if (inputRows.isEmpty()) {
                err.println("No legacy input rows were found.");
                err.flush();
                return ExitCodes.NO_TESTS_FOUND;
            }

            List<LegacyCsvAdapter.LegacyOutputRow> outputRows = new ArrayList<>();
            for (int index = 0; index < inputRows.size(); index++) {
                LegacyCsvAdapter.LegacyInputRow inputRow = inputRows.get(index);
                Path testFile = resolveInputPath(inputRow.testFilePath(), normalizedInputCsv);
                Path productionFile = resolveInputPath(inputRow.productionFilePath(), normalizedInputCsv);

                if (testFile == null || !Files.exists(testFile) || !Files.isRegularFile(testFile)) {
                    throw new IllegalArgumentException("Legacy input contains non-existing test file: " + inputRow.testFilePath());
                }

                if (verbose) {
                    err.printf("[%d/%d] Analyzing: %s%n", index + 1, inputRows.size(), testFile.getFileName());
                    err.flush();
                }

                AnalyzerBuilder builder = Analyzer.builder()
                        .withThreshold(thresholdStrategy)
                        .withEncoding(charset)
                        .withProjectName(resolveProjectName(inputRow.appName(), testFile));

                Analyzer analyzer = builder.build();
                AnalysisResult result;
                if (productionFile != null && Files.exists(productionFile) && Files.isRegularFile(productionFile)) {
                    result = analyzer.analyzeFile(testFile, productionFile);
                } else {
                    result = analyzer.analyzeFile(testFile);
                }

                outputRows.add(adapter.fromAnalysis(inputRow, result));
            }

            writeOutput(normalizedOutput, adapter.formatOutput(outputRows));
            return ExitCodes.SUCCESS;
        } catch (IllegalArgumentException exception) {
            err.println(exception.getMessage());
            err.flush();
            return ExitCodes.ERROR;
        } catch (Exception exception) {
            err.println("Error while executing legacy command: " + safeMessage(exception));
            err.flush();
            return ExitCodes.ERROR;
        }
    }

    private static Path validateInputCsv(Path rawInputCsv) {
        if (rawInputCsv == null) {
            throw new IllegalArgumentException("Input CSV path is required.");
        }

        Path csv = rawInputCsv.toAbsolutePath().normalize();
        if (!Files.exists(csv) || !Files.isRegularFile(csv)) {
            throw new IllegalArgumentException("Input CSV does not exist: " + csv);
        }
        return csv;
    }

    private static Path validateOutputCsv(Path rawOutputCsv) {
        if (rawOutputCsv == null) {
            throw new IllegalArgumentException("Output CSV path is required.");
        }

        Path output = rawOutputCsv.toAbsolutePath().normalize();
        if (Files.exists(output) && Files.isDirectory(output)) {
            throw new IllegalArgumentException("Output path points to a directory: " + output);
        }
        return output;
    }

    private static Path resolveInputPath(String rawPath, Path inputCsvPath) {
        if (rawPath == null || rawPath.isBlank()) {
            return null;
        }

        Path path = Path.of(rawPath);
        if (!path.isAbsolute()) {
            Path parent = inputCsvPath.getParent();
            if (parent != null) {
                path = parent.resolve(path);
            }
        }

        return path.toAbsolutePath().normalize();
    }

    private static String resolveProjectName(String appName, Path testFile) {
        if (appName != null && !appName.isBlank()) {
            return appName;
        }
        if (testFile != null && testFile.getParent() != null && testFile.getParent().getFileName() != null) {
            return testFile.getParent().getFileName().toString();
        }
        return "";
    }

    private static void writeOutput(Path outputCsv, String csvContent) throws Exception {
        Path parent = outputCsv.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Files.writeString(
                outputCsv,
                csvContent,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );
    }

    private static String safeMessage(Throwable throwable) {
        String message = throwable.getMessage();
        if (message == null || message.isBlank()) {
            return throwable.getClass().getSimpleName();
        }
        return message;
    }
}
