package io.testsmell.threshold;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class CustomThresholds implements ThresholdStrategy {

    private final ThresholdStrategy fallbackThresholds;
    private final Map<String, Integer> thresholds;
    private final Set<BigDecimal> excludedMagicNumbers;

    public CustomThresholds(Path yamlPath) {
        this(yamlPath, new DefaultThresholds());
    }

    public CustomThresholds(Path yamlPath, ThresholdStrategy fallbackThresholds) {
        Path configurationPath = Objects.requireNonNull(yamlPath, "yamlPath is required");
        this.fallbackThresholds = Objects.requireNonNullElseGet(fallbackThresholds, DefaultThresholds::new);

        CustomThresholdConfig config = readConfig(configurationPath);
        this.thresholds = extractThresholds(config);
        this.excludedMagicNumbers = extractExcludedMagicNumbers(config);
    }

    @Override
    public int getThreshold(String smellName) {
        if (smellName == null || smellName.isBlank()) {
            return 0;
        }

        String normalizedSmell = normalize(smellName);
        Integer configuredThreshold = thresholds.get(normalizedSmell);
        if (configuredThreshold != null) {
            return configuredThreshold;
        }

        return fallbackThresholds.getThreshold(smellName);
    }

    @Override
    public Set<BigDecimal> getExcludedMagicNumbers() {
        if (!excludedMagicNumbers.isEmpty()) {
            return excludedMagicNumbers;
        }
        return fallbackThresholds.getExcludedMagicNumbers();
    }

    private static CustomThresholdConfig readConfig(Path yamlPath) {
        if (!Files.exists(yamlPath) || !Files.isRegularFile(yamlPath)) {
            throw new IllegalArgumentException("YAML thresholds file does not exist: " + yamlPath);
        }

        ObjectMapper mapper = new ObjectMapper(new YAMLFactory())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        try {
            String yamlContent = Files.readString(yamlPath);
            if (yamlContent.isBlank()) {
                return new CustomThresholdConfig();
            }

            CustomThresholdConfig parsed = mapper.readValue(yamlContent, CustomThresholdConfig.class);
            return parsed == null ? new CustomThresholdConfig() : parsed;
        } catch (IOException exception) {
            throw new IllegalArgumentException("Unable to parse YAML thresholds file: " + yamlPath, exception);
        }
    }

    private static Map<String, Integer> extractThresholds(CustomThresholdConfig config) {
        if (config.thresholds == null || config.thresholds.isEmpty()) {
            return Map.of();
        }

        Map<String, Integer> normalizedThresholds = new LinkedHashMap<>();
        config.thresholds.forEach((smellName, threshold) -> {
            if (smellName == null || smellName.isBlank() || threshold == null) {
                return;
            }
            normalizedThresholds.put(normalize(smellName), Math.max(0, threshold));
        });

        return Map.copyOf(normalizedThresholds);
    }

    private static Set<BigDecimal> extractExcludedMagicNumbers(CustomThresholdConfig config) {
        if (config.exclude == null || config.exclude.magicNumbers == null || config.exclude.magicNumbers.isEmpty()) {
            return Set.of();
        }

        Set<BigDecimal> normalizedValues = new LinkedHashSet<>();
        for (BigDecimal number : config.exclude.magicNumbers) {
            if (number == null) {
                continue;
            }
            normalizedValues.add(number.stripTrailingZeros());
        }

        return Set.copyOf(normalizedValues);
    }

    private static String normalize(String smellName) {
        return smellName.replaceAll("[^a-zA-Z0-9]", "").toLowerCase(Locale.ROOT);
    }

    static final class CustomThresholdConfig {
        public Map<String, Integer> thresholds = Map.of();
        public ExcludeConfig exclude = new ExcludeConfig();
        public FrameworkConfig frameworks = new FrameworkConfig();
    }

    static final class ExcludeConfig {
        public List<BigDecimal> magicNumbers = List.of();
    }

    static final class FrameworkConfig {
        public Boolean autoDetect = Boolean.TRUE;
        public List<String> include = List.of();
    }
}
