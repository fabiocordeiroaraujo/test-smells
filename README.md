# TestSmellDetector v3 (Java)

![Java 17](https://img.shields.io/badge/Java-17-blue)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36)
![License](https://img.shields.io/badge/License-Unspecified-lightgrey)

Detector moderno e extensível de test smells para projetos Java.

## Visão geral

- Motor de análise AST com JavaParser 3.26+ (`testsmell-core`)
- CLI com Picocli e empacotamento fat JAR (`testsmell-cli`)
- Saída JSON (padrão) e CSV de compatibilidade
- Compatível com JUnit 4, JUnit 5 e TestNG
- Integração com POCs via bridge Python externo

## Pré-requisitos

- Java 17
- Maven 3.6+

Com SDKMAN:

```bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk env
```

Sem SDKMAN:

```bash
export JAVA_HOME="$HOME/.sdkman/candidates/java/17.0.16-amzn"
export PATH="$JAVA_HOME/bin:$PATH"
```

## Quick Start

```bash
cd projetos/detectores/ts-java-detector
mvn clean package
java -jar testsmell-cli/target/testsmell-cli-3.0.0.jar analyze /caminho/do/projeto --format json
```

## Instalação / Build

```bash
mvn clean package
```

Build completo com testes:

```bash
mvn clean verify
```

Gerar Javadoc do core:

```bash
mvn -pl testsmell-core javadoc:javadoc
```

## Uso CLI

O binário expõe 3 comandos principais.

### 1) `analyze`

```bash
java -jar testsmell-cli/target/testsmell-cli-3.0.0.jar analyze /path/to/project
```

Exemplo com opções:

```bash
java -jar testsmell-cli/target/testsmell-cli-3.0.0.jar analyze /path/to/project \
  --format json \
  --threshold spadini \
  --granularity method \
  --output results.json
```

### 2) `list-tests`

```bash
java -jar testsmell-cli/target/testsmell-cli-3.0.0.jar list-tests /path/to/project --format json
```

### 3) `legacy`

```bash
java -jar testsmell-cli/target/testsmell-cli-3.0.0.jar legacy input.csv --output Output_TestSmellDetection.csv
```

## Uso via Python bridge

Bridge Python (pacote separado) em:

`projetos/priorizacao-test-smells/testsmell-detector-v3/testsmell-python-bridge`

Instalação local:

```bash
pip install -e ../../projetos/priorizacao-test-smells/testsmell-detector-v3/testsmell-python-bridge
```

Exemplo:

```python
from testsmell_bridge import TestSmellDetectorV3

detector = TestSmellDetectorV3(
    jar_path="/home/s052343334/Projetos/pessoais/metas/mestrado/tools/TestSmellDetector-v3.jar"
)

df = detector.detect("/path/to/java-project")
print(df.head())
```

## Arquitetura

```mermaid
flowchart TD
  CLI[testsmell-cli\nPicocli + formatadores] --> CORE[testsmell-core\nAnalyzer + Smell Rules]
  CORE --> PARSER[JavaParser + SymbolSolver]
  CORE --> FW[TestFrameworkAdapter\nJUnit4/JUnit5/TestNG]
  CORE --> THR[ThresholdStrategy\nDefault/Spadini/Custom]
  BRIDGE[testsmell-python-bridge\n(externo)] --> CLI
```

Estrutura do repositório:

```text
projetos/detectores/ts-java-detector/
├── testsmell-core/      # engine + regras + modelo
├── testsmell-cli/       # comandos analyze/list-tests/legacy
├── scripts/             # cross-validation e utilitários
├── docs/                # arquitetura, smells, exemplos
└── cross-validation-reports/
```

## Smells suportados

### Implementados (21)

1. AssertionRoulette
2. DuplicateAssert
3. MagicNumberTest
4. RedundantAssertion
5. ConditionalTestLogic
6. VerboseTest
7. EagerTest
8. ExceptionHandling
9. DependentTest
10. MysteryGuest
11. ResourceOptimism
12. SleepyTest
13. ConstructorInitialization
14. DefaultTest
15. EmptyTest
16. GeneralFixture
17. IgnoredTest
18. LazyTest
19. PrintStatement
20. SensitiveEquality
21. UnknownTest

### Expansão planejada (fase futura)

- FlakyTestIndicator
- ObscureTest
- TestCodeDuplication
- InappropriateAssertion

Detalhamento completo em `docs/SMELLS.md`.

## Thresholds

### Estratégias nativas

- `default`
- `spadini`
- `custom` (arquivo YAML)

Valores principais:

| Smell                | Default | Spadini |
| -------------------- | ------: | ------: |
| AssertionRoulette    |       1 |       3 |
| EagerTest            |       1 |       4 |
| VerboseTest          |       0 |      13 |
| ConditionalTestLogic |       0 |       0 |
| DependentTest        |       0 |       0 |

Exemplo YAML custom:

```yaml
thresholds:
  assertionRoulette: 2
  eagerTest: 3
  verboseTest: 10

exclude:
  magicNumbers: [0, 1, -1]
```

Uso:

```bash
java -jar testsmell-cli/target/testsmell-cli-3.0.0.jar analyze /path/to/project \
  --threshold /path/to/custom-thresholds.yaml
```

## Formato de saída JSON (padrão)

Exemplo completo:

```json
{
  "projectName": "commons-lang",
  "timestamp": "2026-03-08T12:00:00Z",
  "thresholdUsed": "default",
  "classes": [
    {
      "className": "org.example.StringUtilsTest",
      "filePath": "/repo/src/test/java/org/example/StringUtilsTest.java",
      "methods": [
        {
          "className": "org.example.StringUtilsTest",
          "methodName": "testIsEmpty",
          "filePath": "/repo/src/test/java/org/example/StringUtilsTest.java",
          "startLine": 42,
          "endLine": 58,
          "smells": {
            "AssertionRoulette": {
              "detected": true,
              "count": 3,
              "severity": "WARNING",
              "locations": [
                {
                  "line": 48,
                  "column": 9,
                  "snippet": "assertEquals(true, value)"
                }
              ]
            }
          }
        }
      ],
      "classLevelSmells": {
        "ConstructorInitialization": {
          "detected": false,
          "count": 0,
          "severity": "INFO",
          "locations": []
        }
      }
    }
  ],
  "metadata": {
    "durationMs": 1234,
    "filesAnalyzed": 20,
    "filesFailed": 0,
    "totalMethods": 230,
    "totalSmells": 41,
    "parsingErrors": []
  }
}
```

## Formato de saída CSV

CSV é mantido para compatibilidade com o ecossistema legado e pipelines já existentes.

Header:

```csv
project,file,class,method,AssertionRoulette,DuplicateAssert,EagerTest,EmptyTest,ExceptionHandling,GeneralFixture,IgnoredTest,MagicNumberTest,MysteryGuest,RedundantAssertion,SensitiveEquality,VerboseTest
```

Exemplo de linha:

```csv
commons-lang,StringUtilsTest.java,StringUtilsTest,testIsEmpty,1,0,0,0,0,0,0,0,1,0,0,1
```

## Diferenças v3 vs v2.2 (resumo)

- Java 17 + JavaParser 3.26+ (melhor suporte a sintaxe moderna)
- Arquitetura multi-módulo (core + CLI)
- Corrige bugs históricos (ex.: `DependentTest`, typo de `AssertionRoulette`)
- JSON estruturado por método/classe (CSV legado continua disponível)
- Thresholds configuráveis (`default`, `spadini`, YAML custom)
- Melhor integração com POCs via bridge Python

Ver detalhes completos em `CHANGELOG.md`.

## Build, testes e release do JAR

```bash
# validação completa
mvn clean verify

# fat JAR
mvn clean package -pl testsmell-cli -am

# publicação no workspace tools/
cp testsmell-cli/target/testsmell-cli-3.0.0.jar /home/s052343334/Projetos/pessoais/metas/mestrado/tools/TestSmellDetector-v3.jar

# verificação
java -jar /home/s052343334/Projetos/pessoais/metas/mestrado/tools/TestSmellDetector-v3.jar --version
```

## Cross-validation v2.2 × v3

Scripts disponíveis em `scripts/`:

- `cross-validate.sh`
- `run-cross-validation.sh`
- `compare_results.py`
- `generate_report.py`
- `expected-divergences.md`

Execução em lote:

```bash
chmod +x scripts/run-cross-validation.sh
scripts/run-cross-validation.sh
```

Saídas:

- `data/cross-validation/<projeto>/`
- `data/cross-validation/CROSS_VALIDATION_REPORT.md`

## Documentação adicional

- `docs/ARCHITECTURE.md`
- `docs/SMELLS.md`
- `docs/EXAMPLES.md`
- `CHANGELOG.md`
- `CONTRIBUTING.md`
