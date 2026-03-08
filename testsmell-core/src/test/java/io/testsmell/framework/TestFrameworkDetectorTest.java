package io.testsmell.framework;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class TestFrameworkDetectorTest {

    private final TestFrameworkDetector detector = new TestFrameworkDetector();

    @Test
    void shouldDetectJUnit4ByImports() throws IOException {
        CompilationUnit compilationUnit = parseFixture("junit4/SimpleJUnit4Test.java");

        List<TestFramework> detected = detector.detect(compilationUnit);

        assertThat(detected).containsExactly(TestFramework.JUNIT4);
    }

    @Test
    void shouldDetectJUnit5ByImports() throws IOException {
        CompilationUnit compilationUnit = parseFixture("junit5/SimpleJUnit5Test.java");

        List<TestFramework> detected = detector.detect(compilationUnit);

        assertThat(detected).containsExactly(TestFramework.JUNIT5);
    }

    @Test
    void shouldDetectTestNGByImports() throws IOException {
        CompilationUnit compilationUnit = parseFixture("testng/SimpleTestNGTest.java");

        List<TestFramework> detected = detector.detect(compilationUnit);

        assertThat(detected).containsExactly(TestFramework.TESTNG);
    }

    @Test
    void shouldDetectMixedFrameworkByImports() throws IOException {
        CompilationUnit compilationUnit = parseFixture("mixed/MixedFrameworkTest.java");

        List<TestFramework> detected = detector.detect(compilationUnit);

        assertThat(detected).containsExactly(TestFramework.JUNIT5, TestFramework.JUNIT4);
    }

    @Test
    void shouldReturnUnknownWhenNoSupportedImportsArePresent() {
        CompilationUnit compilationUnit = StaticJavaParser.parse("class NoFrameworkTest { void sample() {} }");

        List<TestFramework> detected = detector.detect(compilationUnit);

        assertThat(detected).containsExactly(TestFramework.UNKNOWN);
    }

    @Test
    void shouldReturnCompositeAdapterForMixedFrameworks() throws IOException {
        CompilationUnit compilationUnit = parseFixture("mixed/MixedFrameworkTest.java");

        TestFrameworkAdapter adapter = detector.getAdapter(compilationUnit);
        MethodDeclaration junit4Method = methodByName(compilationUnit, "legacyJUnit4Test");
        MethodDeclaration junit5Method = methodByName(compilationUnit, "modernJUnit5Test");

        assertThat(adapter).isInstanceOf(CompositeTestFrameworkAdapter.class);
        assertThat(adapter.isTestMethod(junit4Method)).isTrue();
        assertThat(adapter.isTestMethod(junit5Method)).isTrue();
    }

    @Test
    void shouldReturnFrameworkSpecificAdapterWhenSingleFrameworkDetected() throws IOException {
        CompilationUnit compilationUnit = parseFixture("junit5/SimpleJUnit5Test.java");

        TestFrameworkAdapter adapter = detector.getAdapter(compilationUnit);

        assertThat(adapter).isInstanceOf(JUnit5Adapter.class);
    }

    private static MethodDeclaration methodByName(CompilationUnit compilationUnit, String methodName) {
        return compilationUnit.findFirst(MethodDeclaration.class,
                        method -> methodName.equals(method.getNameAsString()))
                .orElseThrow();
    }

    private static CompilationUnit parseFixture(String relativePath) throws IOException {
        String resourcePath = "fixtures/" + relativePath;
        try (InputStream inputStream = TestFrameworkDetectorTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
            String source = new String(Objects.requireNonNull(inputStream).readAllBytes(), StandardCharsets.UTF_8);
            return StaticJavaParser.parse(source);
        }
    }
}
