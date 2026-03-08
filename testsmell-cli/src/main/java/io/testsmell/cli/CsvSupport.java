package io.testsmell.cli;

import java.util.ArrayList;
import java.util.List;

final class CsvSupport {

    private CsvSupport() {
    }

    static String toCsvLine(List<String> values) {
        List<String> safeValues = values == null ? List.of() : values;
        StringBuilder row = new StringBuilder();

        for (int index = 0; index < safeValues.size(); index++) {
            if (index > 0) {
                row.append(',');
            }
            row.append(escape(safeValues.get(index)));
        }

        return row.toString();
    }

    static List<String> parseLine(String line) {
        if (line == null) {
            return List.of();
        }

        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int index = 0; index < line.length(); index++) {
            char currentChar = line.charAt(index);

            if (currentChar == '"') {
                if (inQuotes && index + 1 < line.length() && line.charAt(index + 1) == '"') {
                    current.append('"');
                    index++;
                } else {
                    inQuotes = !inQuotes;
                }
                continue;
            }

            if (currentChar == ',' && !inQuotes) {
                values.add(current.toString());
                current.setLength(0);
                continue;
            }

            current.append(currentChar);
        }

        values.add(current.toString());
        return List.copyOf(values);
    }

    private static String escape(String value) {
        String safe = value == null ? "" : value;
        boolean requiresQuotes = safe.contains(",")
                || safe.contains("\"")
                || safe.contains("\n")
                || safe.contains("\r");

        String escaped = safe.replace("\"", "\"\"");
        return requiresQuotes ? '"' + escaped + '"' : escaped;
    }
}
