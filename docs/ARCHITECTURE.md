# Arquitetura — TestSmellDetector v3

## 1) Visão de módulos

```mermaid
flowchart TD
  CLI[testsmell-cli] --> CORE[testsmell-core]
  CORE --> RULES[SmellRule + Registry]
  CORE --> MODEL[AnalysisResult model]
  CORE --> FW[TestFrameworkAdapter]
  CORE --> TH[ThresholdStrategy]
  CORE --> JP[JavaParser + SymbolSolver]
  BRIDGE[testsmell-python-bridge\n(externo)] --> CLI
```

- `testsmell-core`: parsing, análise, regras e modelo de saída
- `testsmell-cli`: interface de linha de comando e formatadores de saída
- `testsmell-python-bridge` (externo): integração com pipelines Python das POCs

## 2) Fluxo de análise

1. CLI resolve entrada (`analyze`, `list-tests` ou `legacy`)
2. `AnalyzerBuilder` monta `Analyzer` com thresholds, regras e listener
3. `Analyzer` resolve arquivos de teste e arquivos de produção correspondentes
4. `Analyzer` parseia AST com JavaParser + SymbolSolver
5. `TestFrameworkDetector` escolhe `TestFrameworkAdapter`
6. Regras method-level/class-level executam e produzem `SmellDetail`
7. `AnalysisResult` é serializado em JSON (ou convertido para CSV)

## 3) Patterns utilizados

- **Strategy**: `ThresholdStrategy` (`DefaultThresholds`, `SpadiniThresholds`, `CustomThresholds`)
- **Builder**: `AnalyzerBuilder`
- **Registry**: `SmellRuleRegistry`
- **Adapter**: `TestFrameworkAdapter` e implementações por framework
- **Observer (lightweight)**: `AnalysisListener`

## 4) Como adicionar um novo smell

1. Criar classe da regra em `testsmell-core/src/main/java/io/testsmell/rule/...`
2. Implementar `SmellRule` (ou estender `AbstractSmellRule`)
3. Definir `getName()`, `getCategory()`, `isMethodLevel()`
4. Implementar `analyze(...)` e/ou `analyzeClass(...)`
5. Registrar no `SmellRuleRegistry.registerDefaults()`
6. Adicionar testes unitários/fixtures da regra
7. Atualizar `docs/SMELLS.md` e README

## 5) Como adicionar novo framework de testes

1. Criar implementação de `TestFrameworkAdapter`
2. Adicionar lógica de detecção no `TestFrameworkDetector`
3. Ajustar utilitários que reconhecem assertions/anotações
4. Adicionar fixtures e testes de integração
5. Validar impacto na saída JSON/CSV

## 6) Fronteiras de responsabilidade

- Core não depende de IO de CSV legado
- CLI não implementa regras de smell
- Bridge Python não implementa detecção: apenas orquestra CLI/JAR e normaliza saída
