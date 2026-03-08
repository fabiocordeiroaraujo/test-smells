package io.testsmell.cli;

import io.testsmell.model.AnalysisResult;
import io.testsmell.model.ClassSmellResult;
import io.testsmell.model.MethodSmellResult;
import io.testsmell.model.SmellDetail;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class CsvOutputFormatter implements OutputFormatter {

    static final List<String> SMELL_COLUMNS = List.of(
            "AssertionRoulette",
            "DuplicateAssert",
            "EagerTest",
            "EmptyTest",
            "ExceptionHandling",
            "GeneralFixture",
            "IgnoredTest",
            "MagicNumberTest",
            "MysteryGuest",
            "RedundantAssertion",
            "SensitiveEquality",
            "VerboseTest"
    );

    private static final List<String> BASE_COLUMNS = List.of("project", "file", "class", "method");

    private final AnalysisGranularity granularity;

    CsvOutputFormatter(AnalysisGranularity granularity) {
        this.granularity = granularity == null ? AnalysisGranularity.METHOD : granularity;
    }

    @Override
    public String format(AnalysisResult result) {
        StringBuilder csv = new StringBuilder();
        csv.append(CsvSupport.toCsvLine(header())).append(System.lineSeparator());

        if (granularity == AnalysisGranularity.CLASS) {
            appendClassRows(csv, result);
        } else {
            appendMethodRows(csv, result);
        }

        return csv.toString();
    }

    private static List<String> header() {
        List<String> columns = new ArrayList<>(BASE_COLUMNS);
        columns.addAll(SMELL_COLUMNS);
        return List.copyOf(columns);
    }

    private void appendMethodRows(StringBuilder csv, AnalysisResult result) {
        for (ClassSmellResult classResult : result.classes()) {
            for (MethodSmellResult methodResult : classResult.methods()) {
                csv.append(CsvSupport.toCsvLine(toMethodRow(result.projectName(), classResult, methodResult)))
                        .append(System.lineSeparator());
            }
        }
    }

    private void appendClassRows(StringBuilder csv, AnalysisResult result) {
        for (ClassSmellResult classResult : result.classes()) {
            csv.append(CsvSupport.toCsvLine(toClassRow(result.projectName(), classResult)))
                    .append(System.lineSeparator());
        }
    }

    private List<String> toMethodRow(String projectName,
                                     ClassSmellResult classResult,
                                     MethodSmellResult methodResult) {
        List<String> row = new ArrayList<>();
        row.add(projectName);
        row.add(fileName(classResult.filePath()));
        row.add(simpleClassName(classResult.className()));
        row.add(methodResult.methodName());

        for (String smellName : SMELL_COLUMNS) {
            row.add(detected(methodResult.smells(), smellName) ? "1" : "0");
        }

        return List.copyOf(row);
    }

    private List<String> toClassRow(String projectName, ClassSmellResult classResult) {
        List<String> row = new ArrayList<>();
        row.add(projectName);
        row.add(fileName(classResult.filePath()));
        row.add(simpleClassName(classResult.className()));
        row.add("");

        for (String smellName : SMELL_COLUMNS) {
            row.add(classLevelDetected(classResult, smellName) ? "1" : "0");
        }

        return List.copyOf(row);
    }

    private boolean classLevelDetected(ClassSmellResult classResult, String smellName) {
        if (detected(classResult.classLevelSmells(), smellName)) {
            return true;
        }

        for (MethodSmellResult methodResult : classResult.methods()) {
            if (detected(methodResult.smells(), smellName)) {
                return true;
            }
        }

        return false;
    }

    private static boolean detected(Map<String, SmellDetail> smells, String smellName) {
        if (smells == null || smells.isEmpty()) {
            return false;
        }

        SmellDetail directMatch = smells.get(smellName);
        if (directMatch != null) {
            return directMatch.detected();
        }

        String target = normalize(smellName);
        return smells.entrySet().stream()
                .filter(entry -> normalize(entry.getKey()).equals(target))
                .map(Map.Entry::getValue)
                .anyMatch(detail -> detail != null && detail.detected());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.replaceAll("[^a-zA-Z0-9]", "").toLowerCase(Locale.ROOT);
    }

    private static String simpleClassName(String className) {
        if (className == null || className.isBlank()) {
            return "";
        }
        int separator = className.lastIndexOf('.');
        return separator < 0 ? className : className.substring(separator + 1);
    }

    private static String fileName(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return "";
        }

        try {
            Path path = Path.of(filePath);
            if (path.getFileName() == null) {
                return filePath;
            }
            return path.getFileName().toString();
        } catch (Exception ignored) {
            return filePath;
        }
    }
}
