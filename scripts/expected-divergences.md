# Divergências esperadas na comparação v2.2 × v3

Este documento lista diferenças consideradas **esperadas** na validação cruzada entre o TestSmellDetector v2.2 e o v3.

## 1) `DependentTest` (bug fix)

- **Contexto v2.2:** regra com bug conhecido (`String.equals(Stream)`), resultando em baixa ou nenhuma detecção real.
- **Comportamento esperado no v3:** pode haver mais casos detectados (`0 -> 1`) por correção da lógica.
- **Classificação:** `bugfix`.

## 2) `AssertionRoulette` (normalização de nome)

- **Contexto v2.2:** header e nomenclatura possuem inconsistências ortográficas históricas.
- **Comportamento esperado no v3:** nome canônico `AssertionRoulette`, mantendo regra funcional equivalente.
- **Classificação:** não é regressão funcional; diferença nominal é tratada como compatibilidade.

## 3) `ExceptionHandling` (bug fix de falso positivo)

- **Contexto v2.2:** pode considerar fluxos baseados em `assertThrows` como smell.
- **Comportamento esperado no v3:** `assertThrows` (JUnit5) é tratado como alternativa válida, reduzindo falsos positivos (`1 -> 0`).
- **Classificação:** `bugfix`.

## 4) `MysteryGuest` (remoção de viés Android)

- **Contexto v2.2:** heurísticas com hard-code de caminhos Android podem inflar detecção.
- **Comportamento esperado no v3:** sem hard-code Android, com menos falsos positivos (`1 -> 0`).
- **Classificação:** `bugfix`.

## Regra de aceitação

- Divergências fora dos casos acima seguem a classificação padrão:
  - `0 -> 1`: `improvement`
  - `1 -> 0`: `regression`
- O objetivo da Tarefa 12.0 é **zero regressões não documentadas**.
