package io.testsmell.cli;

import io.testsmell.model.AnalysisResult;
import io.testsmell.model.ClassSmellResult;
import io.testsmell.model.MethodSmellResult;
import io.testsmell.model.SmellDetail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class LegacyCsvAdapter {

    private static final List<String> BASE_COLUMNS = List.of(
            "App",
            "TestClass",
            "TestFilePath",
            "ProductionFilePath",
            "RelativeTestFilePath",
            "RelativeProductionFilePath",
            "NumberOfMethods"
    );

    private static final List<String> LEGACY_SMELL_COLUMNS = List.of(
            "Assertion Roulette",
            "Conditional Test Logic",
            "Constructor Initialization",
            "Default Test",
            "EmptyTest",
            "Exception Catching Throwing",
            "General Fixture",
            "Mystery Guest",
            "Print Statement",
            "Redundant Assertion",
            "Sensitive Equality",
            "Verbose Test",
            "Sleepy Test",
            "Eager Test",
            "Lazy Test",
            "Duplicate Assert",
            "Unknown Test",
            "IgnoredTest",
            "Resource Optimism",
            "Magic Number Test",
            "Dependent Test"
    );

    private static final Map<String, String> LEGACY_TO_V3 = Map.ofEntries(
            Map.entry("Assertion Roulette", "AssertionRoulette"),
            Map.entry("Conditional Test Logic", "ConditionalTestLogic"),
            Map.entry("Constructor Initialization", "ConstructorInitialization"),
            Map.entry("Default Test", "DefaultTest"),
            Map.entry("EmptyTest", "EmptyTest"),
            Map.entry("Exception Catching Throwing", "ExceptionHandling"),
            Map.entry("General Fixture", "GeneralFixture"),
            Map.entry("Mystery Guest", "MysteryGuest"),
            Map.entry("Print Statement", "PrintStatement"),
            Map.entry("Redundant Assertion", "RedundantAssertion"),
            Map.entry("Sensitive Equality", "SensitiveEquality"),
            Map.entry("Verbose Test", "VerboseTest"),
            Map.entry("Sleepy Test", "SleepyTest"),
            Map.entry("Eager Test", "EagerTest"),
            Map.entry("Lazy Test", "LazyTest"),
            Map.entry("Duplicate Assert", "DuplicateAssert"),
            Map.entry("Unknown Test", "UnknownTest"),
            Map.entry("IgnoredTest", "IgnoredTest"),
            Map.entry("Resource Optimism", "ResourceOptimism"),
            Map.entry("Magic Number Test", "MagicNumberTest"),
            Map.entry("Dependent Test", "DependentTest")
    );

    List<LegacyInputRow> readInput(Path csvPath) throws IOException {
        List<LegacyInputRow> rows = new ArrayList<>();
        List<String> lines = Files.readAllLines(csvPath, StandardCharsets.UTF_8);

        boolean firstDataLineReached = false;
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (line == null || line.isBlank()) {
                continue;
            }

            List<String> values = CsvSupport.parseLine(line);
            if (values.isEmpty()) {
                continue;
            }

            if (!firstDataLineReached && looksLikeHeader(values)) {
                firstDataLineReached = true;
                continue;
            }

            firstDataLineReached = true;

            if (values.size() < 2) {
                throw new IllegalArgumentException(
                        "Invalid legacy CSV line " + (index + 1) + ": expected at least 2 columns");
            }

            String appName = value(values, 0).trim();
            String testFilePath = value(values, 1).trim();
            String productionFilePath = values.size() > 2 ? value(values, 2).trim() : "";

            if (testFilePath.isBlank()) {
                throw new IllegalArgumentException(
                        "Invalid legacy CSV line " + (index + 1) + ": test file path is required");
            }

            rows.add(new LegacyInputRow(appName, testFilePath, productionFilePath));
        }

        return List.copyOf(rows);
    }

    LegacyOutputRow fromAnalysis(LegacyInputRow input, AnalysisResult analysisResult) {
        Map<String, Integer> smellCounts = new LinkedHashMap<>();
        for (String legacySmell : LEGACY_SMELL_COLUMNS) {
            String canonicalSmell = LEGACY_TO_V3.get(legacySmell);
            smellCounts.put(legacySmell, countDetectedMethods(analysisResult, canonicalSmell));
        }

        String app = input.appName();
        String testPath = input.testFilePath();
        String productionPath = input.productionFilePath();

        return new LegacyOutputRow(
                app,
                fileName(testPath),
                testPath,
                productionPath,
                relativePath(app, testPath),
                relativePath(app, productionPath),
                analysisResult.metadata().totalMethods(),
                smellCounts
        );
    }

    String formatOutput(List<LegacyOutputRow> rows) {
        StringBuilder csv = new StringBuilder();
        csv.append(CsvSupport.toCsvLine(header())).append(System.lineSeparator());

        for (LegacyOutputRow row : rows) {
            csv.append(CsvSupport.toCsvLine(toValues(row))).append(System.lineSeparator());
        }

        return csv.toString();
    }

    private static List<String> header() {
        List<String> columns = new ArrayList<>(BASE_COLUMNS);
        columns.addAll(LEGACY_SMELL_COLUMNS);
        return List.copyOf(columns);
    }

    private static List<String> toValues(LegacyOutputRow row) {
        List<String> values = new ArrayList<>();
        values.add(row.appName());
        values.add(row.testClass());
        values.add(row.testFilePath());
        values.add(row.productionFilePath());
        values.add(row.relativeTestFilePath());
        values.add(row.relativeProductionFilePath());
        values.add(String.valueOf(row.numberOfMethods()));

        for (String smellName : LEGACY_SMELL_COLUMNS) {
            int value = row.smellCounts().getOrDefault(smellName, 0);
            values.add(String.valueOf(Math.max(0, value)));
        }

        return List.copyOf(values);
    }

    private static boolean looksLikeHeader(List<String> values) {
        String first = value(values, 0).trim().toLowerCase(Locale.ROOT);
        String second = values.size() > 1 ? value(values, 1).trim().toLowerCase(Locale.ROOT) : "";
        return ("app".equals(first) || "appname".equals(first))
                && second.contains("test");
    }

    private static int countDetectedMethods(AnalysisResult result, String smellName) {
        if (result == null || smellName == null || smellName.isBlank()) {
            return 0;
        }

        int total = 0;
        for (ClassSmellResult classResult : result.classes()) {
            SmellDetail classLevelDetail = classResult.classLevelSmells().get(smellName);
            if (classLevelDetail != null && classLevelDetail.detected()) {
                total++;
            }

            for (MethodSmellResult methodResult : classResult.methods()) {
                SmellDetail detail = methodResult.smells().get(smellName);
                if (detail != null && detail.detected()) {
                    total++;
                }
            }
        }

        return total;
    }

    private static String value(List<String> values, int index) {
        if (index < 0 || index >= values.size()) {
            return "";
        }
        String value = values.get(index);
        return value == null ? "" : value;
    }

    private static String fileName(String pathValue) {
        if (pathValue == null || pathValue.isBlank()) {
            return "";
        }
        try {
            Path path = Path.of(pathValue);
            if (path.getFileName() == null) {
                return pathValue;
            }
            return path.getFileName().toString();
        } catch (Exception ignored) {
            return pathValue;
        }
    }

    private static String relativePath(String appName, String fullPath) {
        if (appName == null || appName.isBlank() || fullPath == null || fullPath.isBlank()) {
            return "";
        }

        String normalizedPath = fullPath.replace('\\', '/');
        String normalizedApp = appName.replace('\\', '/');
        int appIndex = normalizedPath.lastIndexOf(normalizedApp);
        if (appIndex < 0) {
            return "";
        }

        int start = appIndex + normalizedApp.length();
        if (start < normalizedPath.length() && normalizedPath.charAt(start) == '/') {
            start++;
        }

        if (start >= normalizedPath.length()) {
            return "";
        }

        return normalizedPath.substring(start);
    }

    record LegacyInputRow(String appName, String testFilePath, String productionFilePath) {
        LegacyInputRow {
            appName = appName == null ? "" : appName;
            testFilePath = testFilePath == null ? "" : testFilePath;
            productionFilePath = productionFilePath == null ? "" : productionFilePath;
        }

        boolean hasProductionFile() {
            return !productionFilePath.isBlank();
        }
    }

    record LegacyOutputRow(String appName,
                           String testClass,
                           String testFilePath,
                           String productionFilePath,
                           String relativeTestFilePath,
                           String relativeProductionFilePath,
                           int numberOfMethods,
                           Map<String, Integer> smellCounts) {
        LegacyOutputRow {
            appName = appName == null ? "" : appName;
            testClass = testClass == null ? "" : testClass;
            testFilePath = testFilePath == null ? "" : testFilePath;
            productionFilePath = productionFilePath == null ? "" : productionFilePath;
            relativeTestFilePath = relativeTestFilePath == null ? "" : relativeTestFilePath;
            relativeProductionFilePath = relativeProductionFilePath == null ? "" : relativeProductionFilePath;
            numberOfMethods = Math.max(0, numberOfMethods);
            smellCounts = smellCounts == null ? Map.of() : Map.copyOf(smellCounts);
        }
    }
}
