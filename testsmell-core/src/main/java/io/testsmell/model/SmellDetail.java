package io.testsmell.model;

import java.util.List;
import java.util.Objects;

/**
 * Detalhe de detecção de um smell.
 *
 * @param detected indicador booleano de detecção
 * @param count quantidade de ocorrências
 * @param severity severidade canônica (`INFO`, `WARNING`, `ERROR`)
 * @param locations localizações de evidência no código
 */
public record SmellDetail(boolean detected, int count, String severity, List<Location> locations) {

    public SmellDetail {
        if (count < 0) {
            throw new IllegalArgumentException("count must be >= 0");
        }
        detected = count > 0 || detected;
        if (count == 0) {
            detected = false;
        }
        severity = normalizeSeverity(severity);
        locations = locations == null ? List.of() : List.copyOf(locations);
    }

    /**
     * @return detalhe vazio (não detectado)
     */
    public static SmellDetail none() {
        return new SmellDetail(false, 0, Severity.INFO.name(), List.of());
    }

    /**
     * Cria detalhe detectado com severidade calculada por contagem.
     *
     * @param count quantidade de ocorrências
     * @param locations localizações associadas
     * @return detalhe detectado
     */
    public static SmellDetail detected(int count, List<Location> locations) {
        if (count <= 0) {
            return none();
        }

        Severity severity = count >= 5 ? Severity.ERROR : count >= 2 ? Severity.WARNING : Severity.INFO;
        return new SmellDetail(true, count, severity.name(), locations);
    }

    /**
     * Cria detalhe detectado sem localizações.
     *
     * @param count quantidade de ocorrências
     * @return detalhe detectado
     */
    public static SmellDetail detected(int count) {
        return detected(count, List.of());
    }

    private static String normalizeSeverity(String rawSeverity) {
        String normalized = Objects.requireNonNullElse(rawSeverity, Severity.INFO.name()).trim();
        if (normalized.isEmpty()) {
            return Severity.INFO.name();
        }
        try {
            return Severity.valueOf(normalized.toUpperCase()).name();
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported severity: " + rawSeverity, ex);
        }
    }
}
