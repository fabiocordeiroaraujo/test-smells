package io.testsmell.cli;

import io.testsmell.threshold.CustomThresholds;
import io.testsmell.threshold.DefaultThresholds;
import io.testsmell.threshold.SpadiniThresholds;
import io.testsmell.threshold.ThresholdStrategy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

final class ThresholdStrategyResolver {

    private ThresholdStrategyResolver() {
    }

    static ThresholdStrategy resolve(String rawThresholdValue) {
        String thresholdValue = rawThresholdValue == null ? "default" : rawThresholdValue.trim();
        if (thresholdValue.isEmpty()) {
            return new DefaultThresholds();
        }

        String normalized = thresholdValue.toLowerCase(Locale.ROOT);
        if ("default".equals(normalized)) {
            return new DefaultThresholds();
        }
        if ("spadini".equals(normalized)) {
            return new SpadiniThresholds();
        }
        if ("custom".equals(normalized)) {
            throw new IllegalArgumentException(
                    "Custom threshold requires a YAML path in --threshold (e.g. --threshold /path/to/thresholds.yaml)");
        }

        Path yamlPath = Path.of(thresholdValue).toAbsolutePath().normalize();
        if (!Files.exists(yamlPath) || !Files.isRegularFile(yamlPath)) {
            throw new IllegalArgumentException("Threshold file does not exist: " + yamlPath);
        }

        return new CustomThresholds(yamlPath);
    }
}
