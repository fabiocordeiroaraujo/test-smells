# Contribuindo com o TestSmellDetector v3

## Pré-requisitos

- Java 17
- Maven 3.6+

## Fluxo recomendado

1. Criar branch para a mudança
2. Implementar com testes unitários
3. Rodar validação local:

```bash
mvn clean verify
```

4. Atualizar documentação (`README.md`, `docs/*`, `CHANGELOG.md`) quando aplicável
5. Abrir PR com descrição clara das mudanças

## Convenções

- Regras de smell devem expor nome canônico estável (`getName()`)
- Novas regras devem ser registradas no `SmellRuleRegistry`
- Mudanças de formato de saída precisam preservar compatibilidade de integração

## Javadoc

Para classes públicas do core, manter Javadoc atualizado:

```bash
mvn -pl testsmell-core javadoc:javadoc
```
