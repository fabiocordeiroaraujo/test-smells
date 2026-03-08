package io.testsmell.model;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Resultado de smells para uma classe de teste.
 *
 * @param className nome da classe
 * @param filePath caminho absoluto do arquivo
 * @param methods resultados por método
 * @param classLevelSmells smells de nível de classe
 */
public record ClassSmellResult(
        String className,
        String filePath,
        List<MethodSmellResult> methods,
        Map<String, SmellDetail> classLevelSmells
) {

    public ClassSmellResult {
        className = Objects.requireNonNull(className, "className is required");
        filePath = Objects.requireNonNull(filePath, "filePath is required");
        methods = methods == null ? List.of() : List.copyOf(methods);
        classLevelSmells = classLevelSmells == null ? Map.of() : Map.copyOf(classLevelSmells);
    }
}
