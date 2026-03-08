package io.testsmell.threshold;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CustomThresholdsTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldLoadThresholdsAndExcludedMagicNumbersFromYaml() throws IOException {
        Path yaml = writeYaml("""
                thresholds:
                  assertionRoulette: 2
                  verboseTest: 15
                  magicNumberTest: 0
                exclude:
                  magicNumbers: [0, 1, -1]
                frameworks:
                  autoDetect: true
                  include: [junit4, junit5, testng]
                """);

        ThresholdStrategy thresholds = new CustomThresholds(yaml);

        assertThat(thresholds.getThreshold("assertionRoulette")).isEqualTo(2);
        assertThat(thresholds.getThreshold("verboseTest")).isEqualTo(15);
        assertThat(thresholds.getThreshold("eagerTest")).isEqualTo(1);
        assertThat(thresholds.getExcludedMagicNumbers())
                .containsExactlyInAnyOrder(new BigDecimal("0"), new BigDecimal("1"), new BigDecimal("-1"));
    }

    @Test
    void shouldFallbackToDefaultThresholdsWhenYamlHasPartialValues() throws IOException {
        Path yaml = writeYaml("""
                thresholds:
                  eagerTest: 3
                """);

        ThresholdStrategy thresholds = new CustomThresholds(yaml);

        assertThat(thresholds.getThreshold("eagerTest")).isEqualTo(3);
        assertThat(thresholds.getThreshold("assertionRoulette")).isEqualTo(1);
        assertThat(thresholds.getThreshold("printStatement")).isZero();
    }

    @Test
    void shouldFallbackToDefaultThresholdsForEmptyYaml() throws IOException {
        Path yaml = writeYaml("");

        ThresholdStrategy thresholds = new CustomThresholds(yaml);

        assertThat(thresholds.getThreshold("assertionRoulette")).isEqualTo(1);
        assertThat(thresholds.getThreshold("eagerTest")).isEqualTo(1);
        assertThat(thresholds.getExcludedMagicNumbers()).isEmpty();
    }

    @Test
    void shouldFailWhenYamlFileDoesNotExist() {
        Path missingFile = tempDir.resolve("missing-thresholds.yaml");

        assertThatThrownBy(() -> new CustomThresholds(missingFile))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does not exist");
    }

    private Path writeYaml(String content) throws IOException {
        Path yamlFile = tempDir.resolve("custom-thresholds.yaml");
        return Files.writeString(yamlFile, content);
    }
}