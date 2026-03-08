package io.testsmell.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class TestFileResolver {

    private static final List<String> TEST_DIR_CANDIDATES = List.of(
            "src/test/java",
            "src/test",
            "test"
    );

    private static final Pattern TEST_FILE_PATTERN = Pattern.compile(".*(Test|Tests|IT|Spec)\\.java$");

    public List<Path> findTestFiles(Path projectRoot) {
        if (projectRoot == null || !Files.exists(projectRoot)) {
            return List.of();
        }

        Optional<Path> testDirectory = findTestDir(projectRoot);
        if (testDirectory.isPresent()) {
            return listTestFiles(testDirectory.orElseThrow());
        }

        return listTestFiles(projectRoot);
    }

    public Optional<Path> findProductionFile(Path testFile, Path projectRoot) {
        if (testFile == null || projectRoot == null) {
            return Optional.empty();
        }

        Path normalizedRoot = projectRoot.toAbsolutePath().normalize();
        Path normalizedTestFile = testFile.toAbsolutePath().normalize();
        String testPath = normalizeSlashes(normalizedTestFile);

        Set<Path> candidates = new LinkedHashSet<>();
        addCandidate(candidates, testPath.replace("/src/test/java/", "/src/main/java/"));
        addCandidate(candidates, testPath.replace("/src/test/", "/src/main/"));
        addCandidate(candidates, testPath.replace("/test/", "/src/main/java/"));

        if (normalizedTestFile.startsWith(normalizedRoot)) {
            Path relative = normalizedRoot.relativize(normalizedTestFile);
            if (relative.getNameCount() > 1 && "test".equals(relative.getName(0).toString())) {
                Path fromRelative = normalizedRoot.resolve("src/main/java").resolve(relative.subpath(1, relative.getNameCount()));
                candidates.add(fromRelative);
            }
        }

        return candidates.stream()
                .map(this::stripTestSuffix)
                .map(path -> path.toAbsolutePath().normalize())
                .filter(candidate -> candidate.startsWith(normalizedRoot))
                .filter(Files::exists)
                .findFirst();
    }

    public boolean isTestFile(Path file) {
        if (file == null || file.getFileName() == null) {
            return false;
        }

        String fileName = file.getFileName().toString();
        return TEST_FILE_PATTERN.matcher(fileName).matches();
    }

    public Optional<Path> findTestDir(Path projectRoot) {
        if (projectRoot == null || !Files.exists(projectRoot)) {
            return Optional.empty();
        }

        for (String candidate : TEST_DIR_CANDIDATES) {
            Path candidatePath = projectRoot.resolve(candidate).toAbsolutePath().normalize();
            if (Files.isDirectory(candidatePath)) {
                return Optional.of(candidatePath);
            }
        }

        return Optional.empty();
    }

    private List<Path> listTestFiles(Path baseDirectory) {
        try (Stream<Path> stream = Files.walk(baseDirectory)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(this::isTestFile)
                    .sorted()
                    .toList();
        } catch (IOException exception) {
            return List.of();
        }
    }

    private void addCandidate(Set<Path> candidates, String rawPath) {
        Path candidate = Path.of(rawPath).toAbsolutePath().normalize();
        candidates.add(candidate);
    }

    private Path stripTestSuffix(Path candidate) {
        String fileName = candidate.getFileName() == null ? "" : candidate.getFileName().toString();
        String productionFileName = fileName.replaceAll("(Test|Tests|IT|Spec)\\.java$", ".java");
        if (productionFileName.equals(fileName)) {
            return candidate;
        }

        Path parent = candidate.getParent();
        if (parent == null) {
            return Path.of(productionFileName);
        }

        return parent.resolve(productionFileName);
    }

    private static String normalizeSlashes(Path path) {
        return path.toString().replace('\\', '/');
    }
}