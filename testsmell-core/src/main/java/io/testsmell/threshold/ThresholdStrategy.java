package io.testsmell.threshold;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Estratégia para resolução de thresholds por smell.
 *
 * <p>Implementações típicas: default, Spadini e YAML customizado.</p>
 */
public interface ThresholdStrategy {

    /**
     * Obtém threshold aplicável para um smell.
     *
     * @param smellName nome canônico do smell
     * @return valor de threshold
     */
    int getThreshold(String smellName);

    /**
     * Lista de valores numéricos ignorados para regras de número mágico.
     *
     * @return conjunto de números excluídos
     */
    default Set<BigDecimal> getExcludedMagicNumbers() {
        return Set.of();
    }
}
