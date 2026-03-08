# Exemplos de uso — TestSmellDetector v3

## Exemplo 1 — análise básica de diretório

```bash
java -jar testsmell-cli/target/testsmell-cli-3.0.0.jar analyze /path/to/java-project --format json
```

Saída: JSON por classe/método no stdout.

## Exemplo 2 — threshold customizado

`custom-thresholds.yaml`:

```yaml
thresholds:
  assertionRoulette: 2
  eagerTest: 3
  verboseTest: 10

exclude:
  magicNumbers: [0, 1, -1]
```

Execução:

```bash
java -jar testsmell-cli/target/testsmell-cli-3.0.0.jar analyze /path/to/java-project \
  --threshold /path/to/custom-thresholds.yaml \
  --format json \
  --output out/custom-analysis.json
```

## Exemplo 3 — uso via Python bridge

```python
from testsmell_bridge import TestSmellDetectorV3

detector = TestSmellDetectorV3(
    jar_path="/home/s052343334/Projetos/pessoais/metas/mestrado/tools/TestSmellDetector-v3.jar",
    threshold="default"
)

df = detector.detect("/path/to/java-project")
print(df.shape)
print(df.columns.tolist())
```

## Exemplo 4 — modo legado compatível com v2.2

Input CSV (colunas esperadas):

```csv
app,testFilePath,productionFilePath
commons-lang,/repo/src/test/java/org/example/StringUtilsTest.java,/repo/src/main/java/org/example/StringUtils.java
```

Execução:

```bash
java -jar testsmell-cli/target/testsmell-cli-3.0.0.jar legacy input.csv --output Output_TestSmellDetection_legacy.csv
```

## Exemplo 5 — integração em CI/CD

### GitHub Actions (passo de análise)

```yaml
- name: Build detector
  run: mvn -B -q -f projetos/detectores/ts-java-detector/pom.xml clean package -DskipTests

- name: Analyze tests
  run: |
    java -jar projetos/detectores/ts-java-detector/testsmell-cli/target/testsmell-cli-3.0.0.jar \
      analyze ${{ github.workspace }} --format json --output artifacts/test-smells.json

- name: Upload report
  uses: actions/upload-artifact@v4
  with:
    name: test-smells-report
    path: artifacts/test-smells.json
```

## Comandos auxiliares

Listar arquivos de teste detectados:

```bash
java -jar testsmell-cli/target/testsmell-cli-3.0.0.jar list-tests /path/to/java-project --format plain
```
