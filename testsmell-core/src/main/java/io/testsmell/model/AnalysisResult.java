package io.testsmell.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Resultado agregado de uma execução de análise.
 *
 * @param projectName nome lógico do projeto analisado
 * @param timestamp instante da execução
 * @param thresholdUsed estratégia de threshold utilizada
 * @param classes resultados por classe
 * @param metadata metadados de execução
 */
public record AnalysisResult(
        String projectName,
        Instant timestamp,
        String thresholdUsed,
        List<ClassSmellResult> classes,
        AnalysisMetadata metadata
) {

    public AnalysisResult {
        projectName = Objects.requireNonNull(projectName, "projectName is required");
        timestamp = timestamp == null ? Instant.now() : timestamp;
        thresholdUsed = Objects.requireNonNullElse(thresholdUsed, "default");
        if (thresholdUsed.isBlank()) {
            thresholdUsed = "default";
        }
        classes = classes == null ? List.of() : List.copyOf(classes);
        metadata = Objects.requireNonNull(metadata, "metadata is required");
    }
}
