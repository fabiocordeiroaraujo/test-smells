package io.testsmell.model;

import java.util.List;

public record AnalysisMetadata(
        long durationMs,
        int filesAnalyzed,
        int filesFailed,
        int totalMethods,
        int totalSmells,
        List<String> parsingErrors
) {

    public AnalysisMetadata {
        if (durationMs < 0 || filesAnalyzed < 0 || filesFailed < 0 || totalMethods < 0 || totalSmells < 0) {
            throw new IllegalArgumentException("Analysis metadata values must be >= 0");
        }
        parsingErrors = parsingErrors == null ? List.of() : List.copyOf(parsingErrors);
    }
}
