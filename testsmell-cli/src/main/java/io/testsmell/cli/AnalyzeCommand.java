package io.testsmell.cli;

import io.testsmell.core.AnalysisListener;
import io.testsmell.core.Analyzer;
import io.testsmell.core.AnalyzerBuilder;
import io.testsmell.core.NoOpAnalysisListener;
import io.testsmell.model.AnalysisResult;
import io.testsmell.rule.SmellRule;
import io.testsmell.rule.SmellRuleRegistry;
import io.testsmell.threshold.ThresholdStrategy;
import io.testsmell.util.TestFileResolver;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.Callable;

@Command(
        name = "analyze",
        description = "Analyze a Java project directory or a single .java test file",
        mixinStandardHelpOptions = true,
        exitCodeOnInvalidInput = ExitCodes.ERROR,
        exitCodeOnExecutionException = ExitCodes.ERROR
)
final class AnalyzeCommand implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    @Parameters(index = "0", paramLabel = "PATH", description = "Project directory or a single .java test file")
    private Path inputPath;

    @Option(names = {"-f", "--format"}, defaultValue = "json", description = "Output format: json | csv")
    private String format;

    @Option(names = {"-o", "--output"}, description = "Output file (default: stdout)")
    private Path output;

    @Option(names = {"-t", "--threshold"}, defaultValue = "default",
            description = "Threshold strategy: default | spadini | <yaml-file>")
    private String threshold;

    @Option(names = {"-g", "--granularity"}, defaultValue = "method",
            description = "Granularity: method | class")
    private String granularity;

    @Option(names = {"-r", "--rules"}, split = ",", description = "Comma-separated smell rules to run (optional)")
    private List<String> rules = List.of();

    @Option(names = {"-e", "--encoding"}, defaultValue = "UTF-8",
            description = "Source encoding (default: ${DEFAULT-VALUE})")
    private String encoding;

    @Option(names = {"-p", "--production-path"},
            description = "Production source path (file or directory, optional)")
    private Path productionPath;

    @Option(names = {"-n", "--project-name"},
            description = "Project name (default: derived from input path)")
    private String projectName;

    @Option(names = {"-v", "--verbose"}, description = "Enable verbose logging")
    private boolean verbose;

    @Option(names = "--compact", description = "Compact JSON output (no pretty-print)")
    private boolean compact;

    @Override
    public Integer call() {
        PrintWriter out = spec.commandLine().getOut();
        PrintWriter err = spec.commandLine().getErr();

        try {
            Path resolvedInput = validateInputPath(inputPath);
            Path resolvedOutput = normalizeOptionalPath(output);
            Path resolvedProductionPath = normalizeOptionalPath(productionPath);
            validateOutputPath(resolvedOutput);
            validateProductionPath(resolvedProductionPath);

            OutputFormat outputFormat = OutputFormat.fromCliValue(format);
            AnalysisGranularity resolvedGranularity = AnalysisGranularity.fromCliValue(granularity);
            Charset charset = Charset.forName(encoding);
            ThresholdStrategy thresholdStrategy = ThresholdStrategyResolver.resolve(threshold);

            if (Files.isDirectory(resolvedInput) && new TestFileResolver().findTestFiles(resolvedInput).isEmpty()) {
                err.println("No test files were found in the provided directory.");
                err.flush();
                return ExitCodes.NO_TESTS_FOUND;
            }

            AnalyzerBuilder analyzerBuilder = Analyzer.builder()
                    .withThreshold(thresholdStrategy)
                    .withEncoding(charset)
                    .withListener(createListener(err, resolvedOutput == null, verbose));

            if (resolvedProductionPath != null) {
                analyzerBuilder.withProductionPath(resolvedProductionPath);
            }

            String effectiveProjectName = resolveProjectName(projectName, resolvedInput);
            if (!effectiveProjectName.isBlank()) {
                analyzerBuilder.withProjectName(effectiveProjectName);
            }

            List<SmellRule> selectedRules = resolveRules(rules);
            if (!selectedRules.isEmpty()) {
                analyzerBuilder.withRules(selectedRules.toArray(new SmellRule[0]));
            }

            Analyzer analyzer = analyzerBuilder.build();
            AnalysisResult result = analyzeInput(analyzer, resolvedInput, resolvedProductionPath);

            int exitCode = deriveExitCode(result);
            if (exitCode != ExitCodes.SUCCESS) {
                if (exitCode == ExitCodes.NO_TESTS_FOUND) {
                    err.println("No test methods were found in the provided input.");
                } else {
                    err.println("Analysis finished with errors and no successful test results.");
                }
                err.flush();
                return exitCode;
            }

            OutputFormatter formatter = outputFormat == OutputFormat.JSON
                    ? new JsonOutputFormatter(resolvedGranularity, compact)
                    : new CsvOutputFormatter(resolvedGranularity);

            writeOutput(out, formatter.format(result), resolvedOutput);
            return ExitCodes.SUCCESS;
        } catch (IllegalArgumentException exception) {
            err.println(exception.getMessage());
            err.flush();
            return ExitCodes.ERROR;
        } catch (Exception exception) {
            err.println("Error while executing analyze command: " + safeMessage(exception));
            err.flush();
            return ExitCodes.ERROR;
        }
    }

    private static AnalysisResult analyzeInput(Analyzer analyzer,
                                               Path input,
                                               Path productionPath) {
        if (Files.isDirectory(input)) {
            return analyzer.analyzeDirectory(input);
        }

        if (productionPath != null && Files.isRegularFile(productionPath)) {
            return analyzer.analyzeFile(input, productionPath);
        }

        return analyzer.analyzeFile(input);
    }

    private static List<SmellRule> resolveRules(List<String> requestedRules) {
        if (requestedRules == null || requestedRules.isEmpty()) {
            return List.of();
        }

        SmellRuleRegistry registry = new SmellRuleRegistry().registerDefaults();
        LinkedHashMap<String, SmellRule> selected = new LinkedHashMap<>();
        List<String> unknown = new ArrayList<>();

        for (String requestedRule : requestedRules) {
            if (requestedRule == null || requestedRule.isBlank()) {
                continue;
            }

            String ruleName = requestedRule.trim();
            registry.getByName(ruleName).ifPresentOrElse(
                    rule -> selected.putIfAbsent(rule.getName(), rule),
                    () -> unknown.add(ruleName)
            );
        }

        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("Unknown rule(s): " + String.join(", ", unknown));
        }

        return List.copyOf(selected.values());
    }

    private static AnalysisListener createListener(PrintWriter err, boolean writingToStdout, boolean verbose) {
        boolean progressEnabled = !writingToStdout || verbose;
        if (!progressEnabled && !verbose) {
            return NoOpAnalysisListener.INSTANCE;
        }
        return new CliProgressListener(err, verbose, progressEnabled);
    }

    private static int deriveExitCode(AnalysisResult result) {
        if (result == null) {
            return ExitCodes.ERROR;
        }

        if (result.metadata().filesAnalyzed() == 0) {
            return ExitCodes.NO_TESTS_FOUND;
        }

        if (result.metadata().totalMethods() == 0 && result.metadata().filesFailed() == 0) {
            return ExitCodes.NO_TESTS_FOUND;
        }

        if (result.classes().isEmpty() && result.metadata().filesFailed() > 0) {
            return ExitCodes.ERROR;
        }

        return ExitCodes.SUCCESS;
    }

    private static void writeOutput(PrintWriter out, String content, Path outputPath) throws Exception {
        if (outputPath == null) {
            out.print(content);
            if (!content.endsWith(System.lineSeparator())) {
                out.println();
            }
            out.flush();
            return;
        }

        Path parent = outputPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Files.writeString(
                outputPath,
                content,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );
    }

    private static Path validateInputPath(Path rawInputPath) {
        if (rawInputPath == null) {
            throw new IllegalArgumentException("Input path is required.");
        }

        Path path = rawInputPath.toAbsolutePath().normalize();
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("Input path does not exist: " + path);
        }

        if (Files.isRegularFile(path) && !isJavaFile(path)) {
            throw new IllegalArgumentException("Input file must be a .java test file: " + path);
        }

        if (!Files.isRegularFile(path) && !Files.isDirectory(path)) {
            throw new IllegalArgumentException("Input path must be a directory or .java file: " + path);
        }

        return path;
    }

    private static void validateOutputPath(Path outputPath) {
        if (outputPath != null && Files.exists(outputPath) && Files.isDirectory(outputPath)) {
            throw new IllegalArgumentException("Output path points to a directory: " + outputPath);
        }
    }

    private static void validateProductionPath(Path productionPath) {
        if (productionPath == null) {
            return;
        }
        if (!Files.exists(productionPath)) {
            throw new IllegalArgumentException("Production path does not exist: " + productionPath);
        }
        if (!Files.isDirectory(productionPath) && !Files.isRegularFile(productionPath)) {
            throw new IllegalArgumentException("Production path must be a file or directory: " + productionPath);
        }
    }

    private static String resolveProjectName(String projectName, Path inputPath) {
        if (projectName != null && !projectName.isBlank()) {
            return projectName.trim();
        }

        Path base = Files.isDirectory(inputPath) ? inputPath : inputPath.getParent();
        if (base == null || base.getFileName() == null) {
            return "";
        }
        return base.getFileName().toString();
    }

    private static boolean isJavaFile(Path path) {
        String fileName = path.getFileName() == null ? "" : path.getFileName().toString();
        return fileName.endsWith(".java");
    }

    private static Path normalizeOptionalPath(Path path) {
        if (path == null) {
            return null;
        }
        return path.toAbsolutePath().normalize();
    }

    private static String safeMessage(Throwable throwable) {
        String message = throwable.getMessage();
        if (message == null || message.isBlank()) {
            return throwable.getClass().getSimpleName();
        }
        return message;
    }
}
