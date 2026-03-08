package io.testsmell.model;

import java.util.Map;
import java.util.Objects;

/**
 * Resultado de smells para um método de teste.
 *
 * @param className nome da classe que contém o método
 * @param methodName nome do método de teste
 * @param filePath caminho absoluto do arquivo
 * @param startLine linha inicial do método
 * @param endLine linha final do método
 * @param smells mapa de smells detectados no método
 */
public record MethodSmellResult(
        String className,
        String methodName,
        String filePath,
        int startLine,
        int endLine,
        Map<String, SmellDetail> smells
) {

    public MethodSmellResult {
        className = Objects.requireNonNull(className, "className is required");
        methodName = Objects.requireNonNull(methodName, "methodName is required");
        filePath = Objects.requireNonNull(filePath, "filePath is required");
        if (startLine < 0) {
            throw new IllegalArgumentException("startLine must be >= 0");
        }
        if (endLine < startLine) {
            throw new IllegalArgumentException("endLine must be >= startLine");
        }
        smells = smells == null ? Map.of() : Map.copyOf(smells);
    }
}
