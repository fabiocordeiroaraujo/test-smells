package io.testsmell.threshold;

import java.util.Locale;
import java.util.Map;

public final class SpadiniThresholds implements ThresholdStrategy {

    private static final Map<String, Integer> THRESHOLDS = Map.ofEntries(
        Map.entry("assertionroulette", 3),
        Map.entry("conditionaltestlogic", 0),
        Map.entry("dependenttest", 0),
        Map.entry("eagertest", 4),
        Map.entry("exceptionhandling", 0),
        Map.entry("mysteryguest", 0),
        Map.entry("printstatement", 0),
        Map.entry("resourceoptimism", 0),
        Map.entry("sensitiveequality", 0),
        Map.entry("sleepytest", 0),
        Map.entry("verbosetest", 13)
    );

    @Override
    public int getThreshold(String smellName) {
        if (smellName == null || smellName.isBlank()) {
            return 0;
        }
        return THRESHOLDS.getOrDefault(normalize(smellName), 0);
    }

    private static String normalize(String smellName) {
        return smellName.replaceAll("[^a-zA-Z0-9]", "").toLowerCase(Locale.ROOT);
    }
}
