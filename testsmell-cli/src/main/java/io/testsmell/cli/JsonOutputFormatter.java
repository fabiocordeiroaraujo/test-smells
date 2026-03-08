package io.testsmell.cli;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.testsmell.model.AnalysisResult;
import io.testsmell.model.ClassSmellResult;
import io.testsmell.model.MethodSmellResult;
import io.testsmell.model.SmellDetail;

import java.util.LinkedHashMap;
import java.util.Map;

final class JsonOutputFormatter implements OutputFormatter {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final AnalysisGranularity granularity;
    private final boolean compact;

    JsonOutputFormatter(AnalysisGranularity granularity, boolean compact) {
        this.granularity = granularity == null ? AnalysisGranularity.METHOD : granularity;
        this.compact = compact;
    }

    @Override
    public String format(AnalysisResult result) {
        try {
            Object payload = granularity == AnalysisGranularity.CLASS
                    ? toClassGranularityPayload(result)
                    : result;

            if (compact) {
                return OBJECT_MAPPER.writeValueAsString(payload);
            }
            return OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize analysis result to JSON", exception);
        }
    }

    private static Map<String, Object> toClassGranularityPayload(AnalysisResult result) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("projectName", result.projectName());
        payload.put("timestamp", result.timestamp());
        payload.put("thresholdUsed", result.thresholdUsed());
        payload.put("metadata", result.metadata());

        var classesPayload = result.classes().stream()
                .map(JsonOutputFormatter::toClassPayload)
                .toList();

        payload.put("classes", classesPayload);
        return payload;
    }

    private static Map<String, Object> toClassPayload(ClassSmellResult classResult) {
        Map<String, Object> classPayload = new LinkedHashMap<>();
        classPayload.put("className", classResult.className());
        classPayload.put("filePath", classResult.filePath());
        classPayload.put("smells", aggregateSmells(classResult));
        return classPayload;
    }

    private static Map<String, Integer> aggregateSmells(ClassSmellResult classResult) {
        Map<String, Integer> smells = new LinkedHashMap<>();

        classResult.classLevelSmells().forEach((smellName, detail) -> {
            if (isDetected(detail)) {
                smells.put(smellName, 1);
            } else {
                smells.putIfAbsent(smellName, 0);
            }
        });

        for (MethodSmellResult methodResult : classResult.methods()) {
            methodResult.smells().forEach((smellName, detail) -> {
                if (isDetected(detail)) {
                    smells.put(smellName, 1);
                } else {
                    smells.putIfAbsent(smellName, 0);
                }
            });
        }

        return smells;
    }

    private static boolean isDetected(SmellDetail detail) {
        return detail != null && detail.detected();
    }
}
