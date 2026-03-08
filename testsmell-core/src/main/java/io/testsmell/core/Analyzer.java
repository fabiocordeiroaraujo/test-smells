package io.testsmell.core;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.Problem;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JavaParserTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;
import io.testsmell.framework.TestFrameworkAdapter;
import io.testsmell.framework.TestFrameworkDetector;
import io.testsmell.model.AnalysisMetadata;
import io.testsmell.model.AnalysisResult;
import io.testsmell.model.ClassSmellResult;
import io.testsmell.model.MethodSmellResult;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.SmellRule;
import io.testsmell.threshold.CustomThresholds;
import io.testsmell.threshold.DefaultThresholds;
import io.testsmell.threshold.SpadiniThresholds;
import io.testsmell.threshold.ThresholdStrategy;
import io.testsmell.util.TestFileResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Orquestrador principal da análise de test smells.
 *
 * <p>Responsável por resolver entradas, parsear ASTs, executar regras,
 * consolidar resultados e produzir metadados de execução.</p>
 */
public final class Analyzer {

    private static final Logger LOGGER = LoggerFactory.getLogger(Analyzer.class);

    private static final Set<String> FALLBACK_TEST_ANNOTATIONS = Set.of(
            "Test",
            "ParameterizedTest",
            "RepeatedTest",
            "TestFactory",
            "TestTemplate"
    );

    private final ThresholdStrategy thresholdStrategy;
    private final List<SmellRule> rules;
    private final AnalysisListener listener;
    private final String projectName;
    private final Optional<Path> productionPath;
    private final Charset encoding;
    private final Optional<Duration> timeout;

    private final TestFileResolver testFileResolver;
    private final TestFrameworkDetector frameworkDetector;

    Analyzer(ThresholdStrategy thresholdStrategy,
             List<SmellRule> rules,
             AnalysisListener listener,
             String projectName,
             Path productionPath,
             Charset encoding,
             Duration timeout) {
        this(
                thresholdStrategy,
                rules,
                listener,
                projectName,
                productionPath,
                encoding,
                timeout,
                new TestFileResolver(),
                new TestFrameworkDetector()
        );
    }

    Analyzer(ThresholdStrategy thresholdStrategy,
             List<SmellRule> rules,
             AnalysisListener listener,
             String projectName,
             Path productionPath,
             Charset encoding,
             Duration timeout,
             TestFileResolver testFileResolver,
             TestFrameworkDetector frameworkDetector) {
        this.thresholdStrategy = Objects.requireNonNullElseGet(thresholdStrategy, DefaultThresholds::new);
        this.rules = rules == null ? List.of() : List.copyOf(rules);
        this.listener = Objects.requireNonNullElse(listener, NoOpAnalysisListener.INSTANCE);
        this.projectName = Objects.requireNonNullElse(projectName, "");
        this.productionPath = Optional.ofNullable(productionPath).map(Analyzer::normalizePath);
        this.encoding = Objects.requireNonNull(encoding, "encoding is required");
        this.timeout = normalizeTimeout(timeout);
        this.testFileResolver = Objects.requireNonNull(testFileResolver, "testFileResolver is required");
        this.frameworkDetector = Objects.requireNonNull(frameworkDetector, "frameworkDetector is required");
    }

    /**
     * Cria um novo builder para configuração do analisador.
     *
     * @return instância de {@link AnalyzerBuilder}
     */
    public static AnalyzerBuilder builder() {
        return new AnalyzerBuilder();
    }

    /**
     * Analisa todos os arquivos de teste sob um diretório de projeto.
     *
     * @param projectRoot diretório raiz
     * @return resultado consolidado da análise
     */
    public AnalysisResult analyzeDirectory(Path projectRoot) {
        Path normalizedRoot = normalizePath(Objects.requireNonNull(projectRoot, "projectRoot is required"));
        String effectiveProjectName = resolveProjectName(normalizedRoot);

        Instant timestamp = Instant.now();
        long startedNanos = System.nanoTime();

        List<Path> testFiles = testFileResolver.findTestFiles(normalizedRoot).stream()
                .map(Analyzer::normalizePath)
                .toList();

        List<ClassSmellResult> classResults = new ArrayList<>();
        List<String> parsingErrors = new ArrayList<>();
        int filesFailed = 0;

        notifyListener(listener -> listener.onProgress(0, testFiles.size()));

        for (int index = 0; index < testFiles.size(); index++) {
            Path testFile = testFiles.get(index);
            notifyListener(listener -> listener.onFileStarted(testFile));

            try {
                Optional<Path> productionFile = resolveProductionFile(testFile, normalizedRoot, Optional.empty(), false);
                FileAnalysisOutcome fileOutcome = runWithTimeout(
                        testFile,
                        () -> analyzeFileOutcome(testFile, productionFile, normalizedRoot, effectiveProjectName)
                );

                classResults.addAll(fileOutcome.classResults());
                parsingErrors.addAll(fileOutcome.nonFatalErrors());

                notifyListener(listener -> listener.onFileCompleted(testFile, toFileSummaryResult(testFile, fileOutcome.classResults())));
            } catch (Exception exception) {
                filesFailed++;
                parsingErrors.add(formatError(testFile, exception));
                notifyListener(listener -> listener.onFileFailed(testFile, toException(exception)));
            }

            int progress = index + 1;
            notifyListener(listener -> listener.onProgress(progress, testFiles.size()));
        }

        return buildResult(
                effectiveProjectName,
                timestamp,
                startedNanos,
                classResults,
                testFiles.size(),
                filesFailed,
                parsingErrors
        );
    }

    /**
     * Analisa um único arquivo de teste, com descoberta automática de arquivo de produção.
     *
     * @param testFile arquivo de teste
     * @return resultado da análise
     */
    public AnalysisResult analyzeFile(Path testFile) {
        return analyzeSingleFile(testFile, Optional.empty());
    }

    /**
     * Analisa um único arquivo de teste com arquivo de produção explícito.
     *
     * @param testFile arquivo de teste
     * @param productionFile arquivo de produção relacionado
     * @return resultado da análise
     */
    public AnalysisResult analyzeFile(Path testFile, Path productionFile) {
        Objects.requireNonNull(productionFile, "productionFile is required");
        return analyzeSingleFile(testFile, Optional.of(productionFile));
    }

    private AnalysisResult analyzeSingleFile(Path testFile, Optional<Path> explicitProductionFile) {
        Path normalizedTestFile = normalizePath(Objects.requireNonNull(testFile, "testFile is required"));
        Path projectRoot = inferProjectRoot(normalizedTestFile);
        String effectiveProjectName = resolveProjectName(projectRoot);

        Instant timestamp = Instant.now();
        long startedNanos = System.nanoTime();

        List<ClassSmellResult> classResults = new ArrayList<>();
        List<String> parsingErrors = new ArrayList<>();
        int filesFailed = 0;

        notifyListener(listener -> listener.onProgress(0, 1));
        notifyListener(listener -> listener.onFileStarted(normalizedTestFile));

        try {
            Optional<Path> productionFile = resolveProductionFile(normalizedTestFile, projectRoot, explicitProductionFile, true);
            FileAnalysisOutcome fileOutcome = runWithTimeout(
                    normalizedTestFile,
                    () -> analyzeFileOutcome(normalizedTestFile, productionFile, projectRoot, effectiveProjectName)
            );

            classResults.addAll(fileOutcome.classResults());
            parsingErrors.addAll(fileOutcome.nonFatalErrors());

            notifyListener(listener -> listener.onFileCompleted(
                    normalizedTestFile,
                    toFileSummaryResult(normalizedTestFile, fileOutcome.classResults())));
        } catch (Exception exception) {
            filesFailed = 1;
            parsingErrors.add(formatError(normalizedTestFile, exception));
            notifyListener(listener -> listener.onFileFailed(normalizedTestFile, toException(exception)));
        }

        notifyListener(listener -> listener.onProgress(1, 1));

        return buildResult(
                effectiveProjectName,
                timestamp,
                startedNanos,
                classResults,
                1,
                filesFailed,
                parsingErrors
        );
    }

    private FileAnalysisOutcome analyzeFileOutcome(Path testFile,
                                                   Optional<Path> productionFile,
                                                   Path parserRoot,
                                                   String effectiveProjectName) {
        CompilationUnit testUnit = parseCompilationUnit(testFile, parserRoot);
        TestFrameworkAdapter frameworkAdapter = frameworkDetector.getAdapter(testUnit);

        List<String> nonFatalErrors = new ArrayList<>();
        Optional<CompilationUnit> productionUnit = parseOptionalCompilationUnit(productionFile, parserRoot, nonFatalErrors);

        AnalysisContext context = new AnalysisContext(
                thresholdStrategy,
                testUnit,
                productionUnit,
                frameworkAdapter,
                effectiveProjectName
        );

        List<ClassSmellResult> classResults = analyzeCompilationUnit(testUnit, context, testFile);
        return new FileAnalysisOutcome(classResults, nonFatalErrors);
    }

    private List<ClassSmellResult> analyzeCompilationUnit(CompilationUnit testUnit,
                                                          AnalysisContext context,
                                                          Path testFile) {
        List<ClassOrInterfaceDeclaration> classes = testUnit.findAll(ClassOrInterfaceDeclaration.class).stream()
                .filter(clazz -> !clazz.isInterface())
                .toList();

        List<ClassSmellResult> classResults = new ArrayList<>();
        for (ClassOrInterfaceDeclaration clazz : classes) {
            String className = resolveClassName(clazz, testUnit);
            List<MethodSmellResult> methodResults = analyzeMethods(clazz, className, context, testFile);
            Map<String, SmellDetail> classSmells = analyzeClassLevelSmells(clazz, context, testFile);

            classResults.add(new ClassSmellResult(
                    className,
                    normalizePath(testFile).toString(),
                    methodResults,
                    classSmells
            ));
        }

        return List.copyOf(classResults);
    }

    private List<MethodSmellResult> analyzeMethods(ClassOrInterfaceDeclaration clazz,
                                                   String className,
                                                   AnalysisContext context,
                                                   Path testFile) {
        List<MethodSmellResult> methodResults = new ArrayList<>();

        for (MethodDeclaration method : clazz.getMethods()) {
            if (!isTestMethod(method, context.frameworkAdapter())) {
                continue;
            }

            Map<String, SmellDetail> methodSmells = new LinkedHashMap<>();
            for (SmellRule rule : rules) {
                if (!rule.isMethodLevel()) {
                    continue;
                }
                Map<String, SmellDetail> details = safeAnalyzeMethodRule(rule, method, context, testFile);
                methodSmells.putAll(details);
            }

            int startLine = method.getBegin().map(position -> position.line).orElse(0);
            int endLine = method.getEnd().map(position -> position.line).orElse(startLine);

            methodResults.add(new MethodSmellResult(
                    className,
                    method.getNameAsString(),
                    normalizePath(testFile).toString(),
                    startLine,
                    endLine,
                    methodSmells
            ));
        }

        return List.copyOf(methodResults);
    }

    private Map<String, SmellDetail> analyzeClassLevelSmells(ClassOrInterfaceDeclaration clazz,
                                                              AnalysisContext context,
                                                              Path testFile) {
        Map<String, SmellDetail> classSmells = new LinkedHashMap<>();
        for (SmellRule rule : rules) {
            if (rule.isMethodLevel()) {
                continue;
            }
            Map<String, SmellDetail> details = safeAnalyzeClassRule(rule, clazz, context, testFile);
            classSmells.putAll(details);
        }
        return Map.copyOf(classSmells);
    }

    private Map<String, SmellDetail> safeAnalyzeMethodRule(SmellRule rule,
                                                            MethodDeclaration method,
                                                            AnalysisContext context,
                                                            Path testFile) {
        try {
            return normalizeRuleResult(rule.getName(), rule.analyze(method, context));
        } catch (Exception exception) {
            LOGGER.warn(
                    "Rule '{}' failed for method '{}' in {}",
                    rule.getName(),
                    method.getNameAsString(),
                    testFile,
                    exception
            );
            return Map.of(rule.getName(), SmellDetail.none());
        }
    }

    private Map<String, SmellDetail> safeAnalyzeClassRule(SmellRule rule,
                                                           ClassOrInterfaceDeclaration clazz,
                                                           AnalysisContext context,
                                                           Path testFile) {
        try {
            return normalizeRuleResult(rule.getName(), rule.analyzeClass(clazz, context));
        } catch (Exception exception) {
            LOGGER.warn(
                    "Rule '{}' failed for class '{}' in {}",
                    rule.getName(),
                    clazz.getNameAsString(),
                    testFile,
                    exception
            );
            return Map.of(rule.getName(), SmellDetail.none());
        }
    }

    private Map<String, SmellDetail> normalizeRuleResult(String defaultSmellName,
                                                         Map<String, SmellDetail> rawResult) {
        if (rawResult == null || rawResult.isEmpty()) {
            return Map.of(defaultSmellName, SmellDetail.none());
        }

        Map<String, SmellDetail> normalizedResult = new LinkedHashMap<>();
        for (Map.Entry<String, SmellDetail> entry : rawResult.entrySet()) {
            String smellName = entry.getKey();
            if (smellName == null || smellName.isBlank()) {
                smellName = defaultSmellName;
            }

            SmellDetail detail = entry.getValue() == null ? SmellDetail.none() : entry.getValue();
            normalizedResult.put(smellName, detail);

            if (detail.detected()) {
                String detectedSmellName = smellName;
                SmellDetail detectedDetail = detail;
                notifyListener(listener -> listener.onSmellFound(detectedSmellName, detectedDetail));
            }
        }

        return Map.copyOf(normalizedResult);
    }

    private Optional<CompilationUnit> parseOptionalCompilationUnit(Optional<Path> sourceFile,
                                                                   Path parserRoot,
                                                                   List<String> nonFatalErrors) {
        if (sourceFile.isEmpty()) {
            return Optional.empty();
        }

        Path file = normalizePath(sourceFile.orElseThrow());
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }

        try {
            return Optional.of(parseCompilationUnit(file, parserRoot));
        } catch (Exception exception) {
            nonFatalErrors.add(formatError(file, exception));
            LOGGER.warn("Failed to parse optional source file {}", file, exception);
            return Optional.empty();
        }
    }

    private CompilationUnit parseCompilationUnit(Path sourceFile, Path parserRoot) {
        JavaParser parser = createParser(parserRoot);
        ParseResult<CompilationUnit> parseResult;
        try (var reader = Files.newBufferedReader(sourceFile, encoding)) {
            parseResult = parser.parse(reader);
        } catch (IOException exception) {
            throw new IllegalStateException("I/O error while parsing file: " + sourceFile, exception);
        }

        if (!parseResult.isSuccessful() || parseResult.getResult().isEmpty()) {
            String problems = parseResult.getProblems().stream()
                    .map(Problem::getMessage)
                    .collect(Collectors.joining("; "));
            throw new IllegalStateException("Parse failed: " + problems);
        }

        CompilationUnit compilationUnit = parseResult.getResult().orElseThrow();
        try {
            compilationUnit.setStorage(sourceFile, encoding);
        } catch (RuntimeException exception) {
            LOGGER.debug("Could not set compilation unit storage for {}", sourceFile, exception);
        }
        return compilationUnit;
    }

    private JavaParser createParser(Path projectRoot) {
        ParserConfiguration configuration = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_17);

        configureSymbolSolver(configuration, projectRoot);
        return new JavaParser(configuration);
    }

    private void configureSymbolSolver(ParserConfiguration configuration, Path projectRoot) {
        try {
            CombinedTypeSolver combinedTypeSolver = new CombinedTypeSolver();
            combinedTypeSolver.add(new ReflectionTypeSolver());

            for (Path sourceRoot : sourceRoots(projectRoot)) {
                if (Files.isDirectory(sourceRoot)) {
                    combinedTypeSolver.add(new JavaParserTypeSolver(sourceRoot));
                }
            }

            configuration.setSymbolResolver(new JavaSymbolSolver(combinedTypeSolver));
        } catch (RuntimeException exception) {
            LOGGER.debug("Symbol solver disabled for root {}", projectRoot, exception);
        }
    }

    private List<Path> sourceRoots(Path projectRoot) {
        LinkedHashSet<Path> sourceRoots = new LinkedHashSet<>();

        Path normalizedRoot = projectRoot == null ? null : normalizePath(projectRoot);
        Path candidateRoot = normalizedRoot;
        if (candidateRoot != null && Files.isRegularFile(candidateRoot)) {
            candidateRoot = candidateRoot.getParent();
        }

        if (candidateRoot != null) {
            sourceRoots.add(candidateRoot.resolve("src/main/java"));
            sourceRoots.add(candidateRoot.resolve("src/test/java"));
            sourceRoots.add(candidateRoot.resolve("src/main"));
            sourceRoots.add(candidateRoot.resolve("src/test"));
            sourceRoots.add(candidateRoot);
        }

        productionPath.ifPresent(path -> {
            if (Files.isDirectory(path)) {
                sourceRoots.add(path);
            } else if (path.getParent() != null) {
                sourceRoots.add(path.getParent());
            }
        });

        return sourceRoots.stream().filter(Objects::nonNull).toList();
    }

    private Optional<Path> resolveProductionFile(Path testFile,
                                                 Path projectRoot,
                                                 Optional<Path> explicitProductionFile,
                                                 boolean singleFileMode) {
        Optional<Path> explicitFile = explicitProductionFile
                .map(Analyzer::normalizePath)
                .filter(Files::isRegularFile);
        if (explicitFile.isPresent()) {
            return explicitFile;
        }

        if (productionPath.isPresent()) {
            Path configuredProductionPath = productionPath.orElseThrow();

            if (Files.isDirectory(configuredProductionPath)) {
                Optional<Path> resolved = testFileResolver
                        .findProductionFile(testFile, configuredProductionPath)
                        .map(Analyzer::normalizePath);
                if (resolved.isPresent()) {
                    return resolved;
                }
            } else if (singleFileMode && Files.isRegularFile(configuredProductionPath)) {
                return Optional.of(configuredProductionPath);
            }
        }

        return testFileResolver
                .findProductionFile(testFile, projectRoot)
                .map(Analyzer::normalizePath)
                .filter(Files::isRegularFile);
    }

    private FileAnalysisOutcome runWithTimeout(Path testFile,
                                               Callable<FileAnalysisOutcome> task) throws Exception {
        if (timeout.isEmpty()) {
            return task.call();
        }

        long timeoutMillis = Math.max(1L, timeout.orElseThrow().toMillis());
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<FileAnalysisOutcome> future = executor.submit(task);

        try {
            return future.get(timeoutMillis, TimeUnit.MILLISECONDS);
        } catch (TimeoutException timeoutException) {
            future.cancel(true);
            throw new IllegalStateException(
                    "Timed out after " + timeoutMillis + " ms while analyzing file: " + testFile,
                    timeoutException
            );
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw interruptedException;
        } catch (ExecutionException executionException) {
            Throwable cause = executionException.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            throw new IllegalStateException(cause);
        } finally {
            executor.shutdownNow();
        }
    }

    private AnalysisResult buildResult(String effectiveProjectName,
                                       Instant timestamp,
                                       long startedNanos,
                                       List<ClassSmellResult> classResults,
                                       int filesAnalyzed,
                                       int filesFailed,
                                       List<String> parsingErrors) {
        long durationMs = Math.max(1L, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNanos));

        int totalMethods = classResults.stream()
                .mapToInt(classResult -> classResult.methods().size())
                .sum();

        int methodLevelSmells = classResults.stream()
                .flatMap(classResult -> classResult.methods().stream())
                .flatMap(methodResult -> methodResult.smells().values().stream())
                .mapToInt(detail -> detail.detected() ? 1 : 0)
                .sum();

        int classLevelSmells = classResults.stream()
                .flatMap(classResult -> classResult.classLevelSmells().values().stream())
                .mapToInt(detail -> detail.detected() ? 1 : 0)
                .sum();

        AnalysisMetadata metadata = new AnalysisMetadata(
                durationMs,
                filesAnalyzed,
                filesFailed,
                totalMethods,
                methodLevelSmells + classLevelSmells,
                parsingErrors
        );

        return new AnalysisResult(
                effectiveProjectName,
                timestamp,
                resolveThresholdName(),
                classResults,
                metadata
        );
    }

    private String resolveThresholdName() {
        if (thresholdStrategy instanceof DefaultThresholds) {
            return "default";
        }
        if (thresholdStrategy instanceof SpadiniThresholds) {
            return "spadini";
        }
        if (thresholdStrategy instanceof CustomThresholds) {
            return "custom";
        }

        String simpleName = thresholdStrategy.getClass().getSimpleName();
        if (simpleName == null || simpleName.isBlank()) {
            return "custom";
        }

        return Character.toLowerCase(simpleName.charAt(0)) + simpleName.substring(1);
    }

    private String resolveProjectName(Path sourcePath) {
        if (!projectName.isBlank()) {
            return projectName;
        }

        Path fileName = sourcePath == null ? null : sourcePath.getFileName();
        if (fileName == null) {
            return "unknown-project";
        }
        return fileName.toString();
    }

    private Path inferProjectRoot(Path testFile) {
        Path cursor = Files.isDirectory(testFile) ? testFile : testFile.getParent();

        while (cursor != null) {
            if (Files.exists(cursor.resolve("src"))
                    || Files.exists(cursor.resolve("pom.xml"))
                    || Files.exists(cursor.resolve("build.gradle"))) {
                return normalizePath(cursor);
            }
            cursor = cursor.getParent();
        }

        Path parent = testFile.getParent();
        return parent == null ? normalizePath(testFile) : normalizePath(parent);
    }

    private static Optional<Duration> normalizeTimeout(Duration timeout) {
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            return Optional.empty();
        }
        return Optional.of(timeout);
    }

    private static Path normalizePath(Path path) {
        return path.toAbsolutePath().normalize();
    }

    private static String resolveClassName(ClassOrInterfaceDeclaration clazz, CompilationUnit compilationUnit) {
        return clazz.getFullyQualifiedName().orElseGet(() -> {
            String packageName = compilationUnit.getPackageDeclaration()
                    .map(packageDeclaration -> packageDeclaration.getNameAsString())
                    .orElse("");
            if (packageName.isBlank()) {
                return clazz.getNameAsString();
            }
            return packageName + "." + clazz.getNameAsString();
        });
    }

    private static boolean isTestMethod(MethodDeclaration method, TestFrameworkAdapter frameworkAdapter) {
        if (frameworkAdapter != null && frameworkAdapter.isTestMethod(method)) {
            return true;
        }

        return method.getAnnotations().stream()
                .map(AnnotationExpr::getNameAsString)
                .map(Analyzer::toSimpleName)
                .anyMatch(FALLBACK_TEST_ANNOTATIONS::contains);
    }

    private static String toSimpleName(String annotationName) {
        int separator = annotationName.lastIndexOf('.');
        return separator < 0 ? annotationName : annotationName.substring(separator + 1);
    }

    private static String formatError(Path sourceFile, Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = exception.getClass().getSimpleName();
        }
        return sourceFile + ": " + message;
    }

    private static Exception toException(Exception exception) {
        return exception;
    }

    private static Exception toException(Throwable throwable) {
        if (throwable instanceof Exception exception) {
            return exception;
        }
        return new RuntimeException(throwable);
    }

    private static String classNameFromPath(Path sourceFile) {
        String fileName = sourceFile.getFileName() == null ? "UnknownTest" : sourceFile.getFileName().toString();
        if (!fileName.endsWith(".java")) {
            return fileName;
        }
        return fileName.substring(0, fileName.length() - ".java".length());
    }

    private static ClassSmellResult toFileSummaryResult(Path testFile, List<ClassSmellResult> classResults) {
        if (classResults.size() == 1) {
            return classResults.get(0);
        }

        List<MethodSmellResult> mergedMethods = classResults.stream()
                .flatMap(classResult -> classResult.methods().stream())
                .toList();

        Map<String, SmellDetail> mergedClassSmells = new LinkedHashMap<>();
        for (ClassSmellResult classResult : classResults) {
            classResult.classLevelSmells().forEach(mergedClassSmells::putIfAbsent);
        }

        return new ClassSmellResult(
                classNameFromPath(testFile),
                normalizePath(testFile).toString(),
                mergedMethods,
                mergedClassSmells
        );
    }

    private void notifyListener(Consumer<AnalysisListener> callback) {
        try {
            callback.accept(listener);
        } catch (Exception exception) {
            LOGGER.warn("Listener callback failed", exception);
        }
    }

    private static final class FileAnalysisOutcome {
        private final List<ClassSmellResult> classResults;
        private final List<String> nonFatalErrors;

        private FileAnalysisOutcome(List<ClassSmellResult> classResults, List<String> nonFatalErrors) {
            this.classResults = classResults == null ? List.of() : List.copyOf(classResults);
            this.nonFatalErrors = nonFatalErrors == null ? List.of() : List.copyOf(nonFatalErrors);
        }

        private List<ClassSmellResult> classResults() {
            return classResults;
        }

        private List<String> nonFatalErrors() {
            return nonFatalErrors;
        }
    }
}