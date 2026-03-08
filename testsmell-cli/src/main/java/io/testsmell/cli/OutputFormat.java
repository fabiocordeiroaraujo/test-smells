package io.testsmell.cli;

import java.util.Locale;

enum OutputFormat {
    JSON,
    CSV;

    static OutputFormat fromCliValue(String rawValue) {
        String normalized = rawValue == null ? "json" : rawValue.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "json" -> JSON;
            case "csv" -> CSV;
            default -> throw new IllegalArgumentException(
                    "Unsupported output format: " + rawValue + " (expected: json or csv)");
        };
    }
}
