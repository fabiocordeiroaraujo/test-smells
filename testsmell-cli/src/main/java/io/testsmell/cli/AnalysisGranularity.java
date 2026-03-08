package io.testsmell.cli;

import java.util.Locale;

enum AnalysisGranularity {
    METHOD,
    CLASS;

    static AnalysisGranularity fromCliValue(String rawValue) {
        String normalized = rawValue == null ? "method" : rawValue.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "method" -> METHOD;
            case "class" -> CLASS;
            default -> throw new IllegalArgumentException(
                    "Unsupported granularity: " + rawValue + " (expected: method or class)");
        };
    }
}
