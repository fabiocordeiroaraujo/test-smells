# Changelog

## [3.0.0] - 2026-03-08

### Added

- CLI moderna com Picocli e subcomandos `analyze`, `list-tests`, `legacy`
- Saída JSON como formato padrão, com granularidade por método/classe
- Suporte multi-framework de testes (JUnit 4, JUnit 5, TestNG)
- Estratégias de threshold `default`, `spadini` e `custom` (YAML)
- Integração operacional com Python bridge (`testsmell-bridge`)
- Documentação técnica completa em `docs/`

### Fixed

- Reescrita da detecção de `DependentTest` (corrigindo bug crítico observado no v2.2)
- Correção de nomenclatura/canonicalização de `AssertionRoulette`
- Upgrade de parser para JavaParser 3.26.2+ (compatibilidade com Java 17)
- Melhor tratamento de parsing parcial com registro em `metadata.parsingErrors`

### Improved

- Arquitetura multi-módulo (`testsmell-core` + `testsmell-cli`)
- API de análise com `AnalyzerBuilder` e `SmellRuleRegistry`
- Compatibilidade com modo legado CSV para pipelines existentes
- Preparação de integração com POCs e evolução para extensão VS Code

### Smells no escopo v3

- `ConditionalTestLogic`
- `PrintStatement`
- `ConstructorInitialization`
- `SleepyTest`

> Estes smells fazem parte do conjunto suportado e foram reforçados no fluxo de detecção do v3.

### Breaking changes

- Requer Java 17 (v2.2 era usado majoritariamente com Java 8)
- Interface da CLI foi redesenhada para subcomandos Picocli
- Saída padrão alterada para JSON

### Migration notes (v2.2 -> v3)

- Para integração legado: usar comando `legacy` e manter CSV downstream
- Para integração nova: preferir `analyze ... --format json`
- Para POCs Python: usar `testsmell_bridge.TestSmellDetectorV3`
