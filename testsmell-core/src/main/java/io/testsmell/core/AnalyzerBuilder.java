package io.testsmell.core;

import io.testsmell.rule.SmellRule;
import io.testsmell.rule.SmellRuleRegistry;
import io.testsmell.threshold.DefaultThresholds;
import io.testsmell.threshold.ThresholdStrategy;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Builder fluente para configuração e criação de instâncias de {@link Analyzer}.
 */
public final class AnalyzerBuilder {

    private ThresholdStrategy thresholdStrategy = new DefaultThresholds();
    private List<SmellRule> rules = List.of();
    private boolean rulesConfigured;
    private AnalysisListener listener = NoOpAnalysisListener.INSTANCE;
    private String projectName = "";
    private Path productionPath;
    private Charset encoding = StandardCharsets.UTF_8;
    private Duration timeout;

    AnalyzerBuilder() {
    }

    /**
     * Define estratégia de thresholds.
     *
     * @param thresholdStrategy estratégia desejada
     * @return builder atual
     */
    public AnalyzerBuilder withThreshold(ThresholdStrategy thresholdStrategy) {
        this.thresholdStrategy = Objects.requireNonNullElseGet(thresholdStrategy, DefaultThresholds::new);
        return this;
    }

    /**
     * Define explicitamente as regras a executar.
     *
     * @param smellRules regras de smell
     * @return builder atual
     */
    public AnalyzerBuilder withRules(SmellRule... smellRules) {
        this.rulesConfigured = true;
        if (smellRules == null || smellRules.length == 0) {
            this.rules = List.of();
            return this;
        }

        this.rules = Arrays.stream(smellRules)
                .filter(Objects::nonNull)
                .toList();
        return this;
    }

    /**
     * Define listener de progresso/eventos de análise.
     *
     * @param listener listener alvo
     * @return builder atual
     */
    public AnalyzerBuilder withListener(AnalysisListener listener) {
        this.listener = Objects.requireNonNullElse(listener, NoOpAnalysisListener.INSTANCE);
        return this;
    }

    /**
     * Define nome lógico do projeto para o resultado.
     *
     * @param projectName nome do projeto
     * @return builder atual
     */
    public AnalyzerBuilder withProjectName(String projectName) {
        this.projectName = Objects.requireNonNullElse(projectName, "");
        return this;
    }

    /**
     * Define caminho base para resolução de código de produção.
     *
     * @param productionPath arquivo ou diretório de produção
     * @return builder atual
     */
    public AnalyzerBuilder withProductionPath(Path productionPath) {
        this.productionPath = productionPath;
        return this;
    }

    /**
     * Define encoding de leitura dos fontes.
     *
     * @param encoding charset de leitura
     * @return builder atual
     */
    public AnalyzerBuilder withEncoding(Charset encoding) {
        this.encoding = Objects.requireNonNullElse(encoding, StandardCharsets.UTF_8);
        return this;
    }

    /**
     * Define timeout máximo por arquivo analisado.
     *
     * @param timeout duração limite
     * @return builder atual
     */
    public AnalyzerBuilder withTimeout(Duration timeout) {
        this.timeout = timeout;
        return this;
    }

    /**
     * Cria instância configurada de {@link Analyzer}.
     *
     * @return analyzer pronto para execução
     */
    public Analyzer build() {
        List<SmellRule> configuredRules = resolveRules();
        return new Analyzer(
                thresholdStrategy,
                configuredRules,
                listener,
                projectName,
                productionPath,
                encoding,
                timeout
        );
    }

    private List<SmellRule> resolveRules() {
        if (!rulesConfigured) {
            return new SmellRuleRegistry().registerDefaults().getAll();
        }
        return List.copyOf(rules);
    }
}