package io.testsmell.core;

import io.testsmell.model.AnalysisResult;
import io.testsmell.model.MethodSmellResult;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;
import io.testsmell.rule.SmellRule;
import io.testsmell.rule.complexity.EagerTestRule;
import io.testsmell.threshold.ThresholdStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class AnalyzerTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldBuildAnalyzerWithAllConfigurations() throws IOException {
        Path testFile = writeFile(
                "src/test/java/BuilderTest.java",
                junit5Test("BuilderTest", "assertTrue(true);")
        );
        RecordingListener listener = new RecordingListener();

        Analyzer analyzer = Analyzer.builder()
                .withProjectName("custom-project")
                .withThreshold(new FixedThresholdStrategy())
                .withRules(new ConstantRule("CustomRule", true))
                .withListener(listener)
                .withProductionPath(tempDir.resolve("src/main/java"))
                .withEncoding(StandardCharsets.ISO_8859_1)
                .withTimeout(Duration.ofMillis(250))
                .build();

        AnalysisResult result = analyzer.analyzeFile(testFile);

        assertThat(result.projectName()).isEqualTo("custom-project");
        assertThat(firstMethod(result).smells()).containsKey("CustomRule");
        assertThat(listener.fileStarted.get()).isEqualTo(1);
    }

    @Test
    void shouldUseDefaultRulesWhenRulesAreNotProvided() throws IOException {
        Path testFile = writeFile(
                "src/test/java/EmptyByDefaultTest.java",
                junit5Test("EmptyByDefaultTest", "")
        );

        Analyzer analyzer = Analyzer.builder().build();
        AnalysisResult result = analyzer.analyzeFile(testFile);

        assertThat(firstMethod(result).smells()).containsKey("EmptyTest");
    }

    @Test
    void shouldUseOnlyProvidedRulesWhenConfigured() throws IOException {
        Path testFile = writeFile(
                "src/test/java/OnlyCustomRuleTest.java",
                junit5Test("OnlyCustomRuleTest", "assertTrue(true);")
        );

        Analyzer analyzer = Analyzer.builder()
                .withRules(new ConstantRule("OnlyRule", false))
                .build();

        AnalysisResult result = analyzer.analyzeFile(testFile);

        assertThat(firstMethod(result).smells()).containsOnlyKeys("OnlyRule");
    }

    @Test
    void shouldAnalyzeDirectoryWithMultipleTestFiles() throws IOException {
        writeFile("src/test/java/FirstDirectoryTest.java", junit5Test("FirstDirectoryTest", "assertTrue(true);"));
        writeFile("src/test/java/SecondDirectoryTest.java", junit5Test("SecondDirectoryTest", "assertTrue(true);"));

        Analyzer analyzer = Analyzer.builder().build();
        AnalysisResult result = analyzer.analyzeDirectory(tempDir);

        assertThat(result.metadata().filesAnalyzed()).isEqualTo(2);
        assertThat(result.metadata().filesFailed()).isZero();
        assertThat(result.classes()).hasSize(2);
    }

    @Test
    void shouldContinueWhenDirectoryContainsInvalidJavaFile() throws IOException {
        writeFile("src/test/java/ValidOneTest.java", junit5Test("ValidOneTest", "assertTrue(true);"));
        writeFile("src/test/java/ValidTwoTest.java", junit5Test("ValidTwoTest", "assertTrue(true);"));
        writeFile("src/test/java/BrokenTest.java", invalidJavaTest());

        Analyzer analyzer = Analyzer.builder().build();
        AnalysisResult result = analyzer.analyzeDirectory(tempDir);

        assertThat(result.metadata().filesAnalyzed()).isEqualTo(3);
        assertThat(result.metadata().filesFailed()).isEqualTo(1);
        assertThat(result.classes()).hasSize(2);
        assertThat(result.metadata().parsingErrors()).isNotEmpty();
    }

    @Test
    void shouldNotifyListenerOnProgressAndFailures() throws IOException {
        writeFile("src/test/java/ValidListenerTest.java", junit5Test("ValidListenerTest", "assertTrue(true);"));
        writeFile("src/test/java/BrokenListenerTest.java", invalidJavaTest());

        RecordingListener listener = new RecordingListener();
        Analyzer analyzer = Analyzer.builder()
                .withListener(listener)
                .build();

        analyzer.analyzeDirectory(tempDir);

        assertThat(listener.fileStarted.get()).isEqualTo(2);
        assertThat(listener.fileCompleted.get()).isEqualTo(1);
        assertThat(listener.fileFailed.get()).isEqualTo(1);
        assertThat(listener.progress).contains(0, 2);
    }

    @Test
    void shouldAnalyzeSingleFile() throws IOException {
        Path testFile = writeFile("src/test/java/SingleFileTest.java", junit5Test("SingleFileTest", "assertTrue(true);"));

        Analyzer analyzer = Analyzer.builder().build();
        AnalysisResult result = analyzer.analyzeFile(testFile);

        assertThat(result.metadata().filesAnalyzed()).isEqualTo(1);
        assertThat(result.metadata().filesFailed()).isZero();
        assertThat(result.metadata().totalMethods()).isEqualTo(1);
        assertThat(result.classes()).hasSize(1);
    }

    @Test
    void shouldAnalyzeFileWithExplicitProductionFile() throws IOException {
        Path productionFile = writeFile(
                "src/main/java/Calculator.java",
                """
                class Calculator {
                    int sum(int a, int b) { return a + b; }
                    int sub(int a, int b) { return a - b; }
                }
                """
        );

        Path testFile = writeFile(
                "src/test/java/CalculatorTest.java",
                """
                import org.junit.jupiter.api.Test;
                import static org.junit.jupiter.api.Assertions.assertEquals;

                class CalculatorTest {
                    @Test
                    void shouldExerciseMultipleSutMethods() {
                        Calculator sut = new Calculator();
                        assertEquals(3, sut.sum(1, 2));
                        assertEquals(1, sut.sub(2, 1));
                    }
                }
                """
        );

        Analyzer analyzer = Analyzer.builder()
                .withRules(new EagerTestRule())
                .build();

        AnalysisResult result = analyzer.analyzeFile(testFile, productionFile);

        assertThat(firstMethod(result).smells()).containsKey("EagerTest");
        assertThat(firstMethod(result).smells().get("EagerTest").detected()).isTrue();
    }

    @Test
    void shouldReturnFailureMetadataWhenSingleFileParsingFails() throws IOException {
        Path invalidTest = writeFile("src/test/java/SingleBrokenTest.java", invalidJavaTest());

        Analyzer analyzer = Analyzer.builder().build();
        AnalysisResult result = analyzer.analyzeFile(invalidTest);

        assertThat(result.metadata().filesAnalyzed()).isEqualTo(1);
        assertThat(result.metadata().filesFailed()).isEqualTo(1);
        assertThat(result.classes()).isEmpty();
        assertThat(result.metadata().parsingErrors()).isNotEmpty();
    }

    @Test
    void shouldConvertRuleExceptionIntoNoneDetail() throws IOException {
        Path testFile = writeFile("src/test/java/RuleExceptionTest.java", junit5Test("RuleExceptionTest", "assertTrue(true);"));

        Analyzer analyzer = Analyzer.builder()
                .withRules(new ExplodingRule())
                .build();

        AnalysisResult result = analyzer.analyzeFile(testFile);
        SmellDetail detail = firstMethod(result).smells().get("ExplodingRule");

        assertThat(detail).isNotNull();
        assertThat(detail.detected()).isFalse();
        assertThat(detail.count()).isZero();
    }

    @Test
    void shouldApplyTimeoutPerFileWhenConfigured() throws IOException {
        Path testFile = writeFile("src/test/java/SlowTimeoutTest.java", junit5Test("SlowTimeoutTest", "assertTrue(true);"));

        Analyzer analyzer = Analyzer.builder()
                .withRules(new SlowRule(Duration.ofMillis(250)))
                .withTimeout(Duration.ofMillis(25))
                .build();

        AnalysisResult result = analyzer.analyzeFile(testFile);

        assertThat(result.metadata().filesFailed()).isEqualTo(1);
        assertThat(result.classes()).isEmpty();
        assertThat(result.metadata().parsingErrors()).anyMatch(error -> error.contains("Timed out"));
    }

    @Test
    void shouldPopulateAnalysisMetadataWithCountsAndPositiveDuration() throws IOException {
        writeFile("src/test/java/MetadataValidTest.java", junit5Test("MetadataValidTest", "assertTrue(true);"));
        writeFile("src/test/java/MetadataBrokenTest.java", invalidJavaTest());

        Analyzer analyzer = Analyzer.builder().build();
        AnalysisResult result = analyzer.analyzeDirectory(tempDir);

        assertThat(result.metadata().durationMs()).isGreaterThan(0);
        assertThat(result.metadata().filesAnalyzed()).isEqualTo(2);
        assertThat(result.metadata().filesFailed()).isEqualTo(1);
        assertThat(result.metadata().totalMethods()).isEqualTo(1);
    }

    private MethodSmellResult firstMethod(AnalysisResult result) {
        return result.classes().stream()
                .flatMap(classResult -> classResult.methods().stream())
                .findFirst()
                .orElseThrow();
    }

    private Path writeFile(String relativePath, String content) throws IOException {
        Path file = tempDir.resolve(relativePath);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private String junit5Test(String className, String body) {
        return """
                import org.junit.jupiter.api.Test;
                import static org.junit.jupiter.api.Assertions.assertTrue;

                class %s {
                    @Test
                    void shouldRun() {
                        %s
                    }
                }
                """.formatted(className, body);
    }

    private String invalidJavaTest() {
        return """
                import org.junit.jupiter.api.Test;

                class BrokenTest {
                    @Test
                    void shouldNotParse( {
                        assert true;
                    }
                }
                """;
    }

    private static final class RecordingListener implements AnalysisListener {

        private final AtomicInteger fileStarted = new AtomicInteger();
        private final AtomicInteger fileCompleted = new AtomicInteger();
        private final AtomicInteger fileFailed = new AtomicInteger();
        private final List<Integer> progress = Collections.synchronizedList(new ArrayList<>());

        @Override
        public void onFileStarted(Path filePath) {
            fileStarted.incrementAndGet();
        }

        @Override
        public void onFileCompleted(Path filePath, io.testsmell.model.ClassSmellResult result) {
            fileCompleted.incrementAndGet();
        }

        @Override
        public void onFileFailed(Path filePath, Exception exception) {
            fileFailed.incrementAndGet();
        }

        @Override
        public void onSmellFound(String smellName, SmellDetail detail) {
        }

        @Override
        public void onProgress(int current, int total) {
            progress.add(current);
        }
    }

    private static final class FixedThresholdStrategy implements ThresholdStrategy {
        @Override
        public int getThreshold(String smellName) {
            return 1;
        }
    }

    private static final class ConstantRule implements SmellRule {

        private final String name;
        private final boolean detected;

        private ConstantRule(String name, boolean detected) {
            this.name = name;
            this.detected = detected;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public SmellCategory getCategory() {
            return SmellCategory.SEMANTIC;
        }

        @Override
        public boolean isMethodLevel() {
            return true;
        }

        @Override
        public Map<String, SmellDetail> analyze(com.github.javaparser.ast.body.MethodDeclaration method,
                                                AnalysisContext context) {
            return Map.of(name, detected ? SmellDetail.detected(1) : SmellDetail.none());
        }
    }

    private static final class ExplodingRule implements SmellRule {

        @Override
        public String getName() {
            return "ExplodingRule";
        }

        @Override
        public SmellCategory getCategory() {
            return SmellCategory.SEMANTIC;
        }

        @Override
        public boolean isMethodLevel() {
            return true;
        }

        @Override
        public Map<String, SmellDetail> analyze(com.github.javaparser.ast.body.MethodDeclaration method,
                                                AnalysisContext context) {
            throw new IllegalStateException("boom");
        }
    }

    private static final class SlowRule implements SmellRule {

        private final Duration delay;

        private SlowRule(Duration delay) {
            this.delay = delay;
        }

        @Override
        public String getName() {
            return "SlowRule";
        }

        @Override
        public SmellCategory getCategory() {
            return SmellCategory.SEMANTIC;
        }

        @Override
        public boolean isMethodLevel() {
            return true;
        }

        @Override
        public Map<String, SmellDetail> analyze(com.github.javaparser.ast.body.MethodDeclaration method,
                                                AnalysisContext context) {
            try {
                Thread.sleep(delay.toMillis());
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
            }
            return Map.of(getName(), SmellDetail.none());
        }
    }
}