package io.testsmell.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelRecordsTest {

    @Test
    void shouldCreateLocationRecord() {
        Location location = new Location(12, 3, "assertEquals(1, value)");

        assertThat(location.line()).isEqualTo(12);
        assertThat(location.column()).isEqualTo(3);
        assertThat(location.snippet()).isEqualTo("assertEquals(1, value)");
    }

    @Test
    void shouldRejectNegativeLocationCoordinates() {
        assertThatThrownBy(() -> new Location(-1, 0, ""))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new Location(1, -1, ""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldDefensivelyCopyMethodSmellsMap() {
        Map<String, SmellDetail> smells = new HashMap<>();
        smells.put("AssertionRoulette", SmellDetail.detected(2));

        MethodSmellResult result = new MethodSmellResult(
                "io.test.SampleTest",
                "testMethod",
                "/tmp/SampleTest.java",
                10,
                20,
                smells
        );

        smells.clear();
        assertThat(result.smells()).hasSize(1);
    }

    @Test
    void shouldDefensivelyCopyClassResultCollections() {
        List<MethodSmellResult> methods = new ArrayList<>();
        methods.add(new MethodSmellResult("A", "m", "a.java", 1, 2, Map.of()));

        Map<String, SmellDetail> classSmells = new HashMap<>();
        classSmells.put("DefaultTest", SmellDetail.none());

        ClassSmellResult result = new ClassSmellResult("A", "a.java", methods, classSmells);

        methods.clear();
        classSmells.clear();

        assertThat(result.methods()).hasSize(1);
        assertThat(result.classLevelSmells()).hasSize(1);
    }

    @Test
    void shouldDefensivelyCopyParsingErrorsList() {
        List<String> parsingErrors = new ArrayList<>();
        parsingErrors.add("Parse failed for X.java");

        AnalysisMetadata metadata = new AnalysisMetadata(100, 2, 1, 10, 3, parsingErrors);

        parsingErrors.clear();
        assertThat(metadata.parsingErrors()).containsExactly("Parse failed for X.java");
    }

    @Test
    void shouldKeepRecordEqualityForAnalysisResult() {
        AnalysisMetadata metadata = new AnalysisMetadata(1, 1, 0, 1, 1, List.of());

        AnalysisResult first = new AnalysisResult(
                "project",
                Instant.parse("2026-03-04T00:00:00Z"),
                "default",
                List.of(),
                metadata
        );

        AnalysisResult second = new AnalysisResult(
                "project",
                Instant.parse("2026-03-04T00:00:00Z"),
                "default",
                List.of(),
                metadata
        );

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }
}
