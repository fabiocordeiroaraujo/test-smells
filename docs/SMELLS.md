# Smells suportados (v3)

## 1) Tabela consolidada

| Smell                     | Categoria  | Descrição curta                                        | Threshold default | Threshold Spadini |
| ------------------------- | ---------- | ------------------------------------------------------ | ----------------: | ----------------: |
| AssertionRoulette         | ASSERTION  | Múltiplas asserts sem mensagens explicativas           |                 1 |                 3 |
| DuplicateAssert           | ASSERTION  | Assert repetido para mesma condição                    |                 0 |                 0 |
| MagicNumberTest           | ASSERTION  | Literais mágicos em asserts                            |                 0 |                 0 |
| RedundantAssertion        | ASSERTION  | Assert sempre verdadeiro/falso                         |                 0 |                 0 |
| ConditionalTestLogic      | COMPLEXITY | Fluxo condicional dentro de teste                      |                 0 |                 0 |
| VerboseTest               | COMPLEXITY | Teste com excesso de instruções                        |                 0 |                13 |
| EagerTest                 | COMPLEXITY | Teste exercita múltiplos comportamentos do SUT         |                 1 |                 4 |
| ExceptionHandling         | COMPLEXITY | Controle manual de exceções no teste                   |                 0 |                 0 |
| DependentTest             | DEPENDENCY | Dependência de ordem/estado entre testes               |                 0 |                 0 |
| MysteryGuest              | DEPENDENCY | Dependência de recurso externo oculto                  |                 0 |                 0 |
| ResourceOptimism          | DEPENDENCY | Suposição otimista de recurso externo                  |                 0 |                 0 |
| SleepyTest                | DEPENDENCY | Uso de espera temporal explícita                       |                 0 |                 0 |
| ConstructorInitialization | DESIGN     | Inicialização via construtor em vez de setup           |                 0 |                 0 |
| DefaultTest               | DESIGN     | Classe de teste default/template sem evolução adequada |                 0 |                 0 |
| EmptyTest                 | DESIGN     | Método de teste sem lógica executável                  |                 0 |                 0 |
| GeneralFixture            | DESIGN     | Fixture geral demais para métodos do teste             |                 0 |                 0 |
| IgnoredTest               | DESIGN     | Testes ignorados/desabilitados                         |                 0 |                 0 |
| LazyTest                  | DESIGN     | Múltiplos testes exercitando o mesmo método do SUT     |                 0 |                 0 |
| PrintStatement            | OUTPUT     | `print/println/printf/write` em teste                  |                 0 |                 0 |
| SensitiveEquality         | OUTPUT     | Comparação frágil baseada em `toString()`              |                 0 |                 0 |
| UnknownTest               | SEMANTIC   | Teste sem assertiva verificável                        |                 0 |                 0 |

> Observação: thresholds explícitos em código para `default/spadini` cobrem principalmente smells parametrizados (ex.: `AssertionRoulette`, `EagerTest`, `VerboseTest`); os demais operam com zero como baseline de detecção.

## 2) Mapeamento por categoria

- **ASSERTION**: AssertionRoulette, DuplicateAssert, MagicNumberTest, RedundantAssertion
- **COMPLEXITY**: ConditionalTestLogic, VerboseTest, EagerTest, ExceptionHandling
- **DEPENDENCY**: DependentTest, MysteryGuest, ResourceOptimism, SleepyTest
- **DESIGN**: ConstructorInitialization, DefaultTest, EmptyTest, GeneralFixture, IgnoredTest, LazyTest
- **OUTPUT**: PrintStatement, SensitiveEquality
- **SEMANTIC**: UnknownTest

## 3) Referências acadêmicas / catálogo

- Catálogo acadêmico local (workspace): `files/catalog/`
- Definições de smells e exemplos: `definicoes/ts-detector.md`
- Referência clássica do domínio: https://testsmells.org

## 4) Evolução planejada (não implementada nesta baseline)

- FlakyTestIndicator
- ObscureTest
- TestCodeDuplication
- InappropriateAssertion
