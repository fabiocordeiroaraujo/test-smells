package io.testsmell.rule;

import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.framework.TestFrameworkAdapter;
import io.testsmell.framework.TestFrameworkDetector;
import io.testsmell.model.Location;
import io.testsmell.model.SmellDetail;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Implementação base para regras de smell com utilitários comuns.
 *
 * <p>Centraliza lógica de identificação de métodos de teste, resolução de
 * threshold e criação de {@link SmellDetail}.</p>
 */
public abstract class AbstractSmellRule implements SmellRule {

    private static final TestFrameworkDetector TEST_FRAMEWORK_DETECTOR = new TestFrameworkDetector();

    private static final Set<String> TEST_ANNOTATIONS = Set.of(
            "Test",
            "ParameterizedTest",
            "RepeatedTest",
            "TestFactory",
            "TestTemplate"
    );

    /**
     * Cria detalhe de smell com base na contagem e localizações.
     *
     * @param count número de ocorrências
     * @param locations localizações associadas
     * @return detalhe detectado ou {@link SmellDetail#none()}
     */
    protected SmellDetail createDetail(int count, List<Location> locations) {
        if (count <= 0) {
            return SmellDetail.none();
        }
        return SmellDetail.detected(count, locations);
    }

    /**
     * Cria detalhe de smell sem localizações.
     *
     * @param count número de ocorrências
     * @return detalhe detectado ou {@link SmellDetail#none()}
     */
    protected SmellDetail createDetail(int count) {
        return createDetail(count, List.of());
    }

    /**
     * Resolve threshold da regra no contexto de análise.
     *
     * @param context contexto atual
     * @return threshold configurado para a regra
     */
    protected int threshold(AnalysisContext context) {
        if (context == null || context.thresholdStrategy() == null) {
            return 0;
        }
        return context.thresholdStrategy().getThreshold(getName());
    }

    /**
     * Verifica se o método possui anotação de teste conhecida.
     *
     * @param method método analisado
     * @return {@code true} quando há anotação de teste suportada
     */
    protected boolean isTestMethod(MethodDeclaration method) {
        return getTestAnnotation(method).isPresent();
    }

    /**
     * Verifica se o método é teste usando adaptador de framework quando disponível.
     *
     * @param method método analisado
     * @param context contexto de análise
     * @return {@code true} quando identificado como método de teste
     */
    protected boolean isTestMethod(MethodDeclaration method, AnalysisContext context) {
        if (method == null) {
            return false;
        }

        if (context == null || context.testUnit() == null) {
            return isTestMethod(method);
        }

        TestFrameworkAdapter adapter = context.frameworkAdapter() == null
                ? TEST_FRAMEWORK_DETECTOR.getAdapter(context.testUnit())
                : context.frameworkAdapter();
        return adapter.isTestMethod(method) || isTestMethod(method);
    }

    /**
     * Obtém nome simples da anotação de teste, quando existir.
     *
     * @param method método alvo
     * @return anotação de teste encontrada
     */
    protected Optional<String> getTestAnnotation(MethodDeclaration method) {
        if (method == null) {
            return Optional.empty();
        }

        return method.getAnnotations().stream()
                .map(AbstractSmellRule::toSimpleName)
                .filter(TEST_ANNOTATIONS::contains)
                .findFirst();
    }

    private static String toSimpleName(AnnotationExpr annotation) {
        String name = annotation.getNameAsString();
        int separator = name.lastIndexOf('.');
        return separator < 0 ? name : name.substring(separator + 1);
    }
}
