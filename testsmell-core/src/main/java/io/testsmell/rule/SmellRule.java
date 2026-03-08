package io.testsmell.rule;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import io.testsmell.core.AnalysisContext;
import io.testsmell.model.SmellCategory;
import io.testsmell.model.SmellDetail;

import java.util.Collections;
import java.util.Map;

/**
 * Contrato base para regras de detecção de test smells.
 *
 * <p>Cada implementação define um nome canônico de smell, uma categoria
 * e o nível de análise (método ou classe).</p>
 */
public interface SmellRule {

    /**
     * @return nome canônico do smell (ex.: {@code AssertionRoulette})
     */
    String getName();

    /**
     * @return categoria do smell
     */
    SmellCategory getCategory();

    /**
     * @return {@code true} quando a regra opera em nível de método,
     *         {@code false} quando opera em nível de classe
     */
    boolean isMethodLevel();

    /**
     * Executa a regra para um método de teste.
     *
     * @param method método alvo
     * @param context contexto de análise
     * @return mapa smell -> detalhe
     */
    default Map<String, SmellDetail> analyze(MethodDeclaration method, AnalysisContext context) {
        return Collections.emptyMap();
    }

    /**
     * Executa a regra para uma classe de teste.
     *
     * @param clazz classe alvo
     * @param context contexto de análise
     * @return mapa smell -> detalhe
     */
    default Map<String, SmellDetail> analyzeClass(ClassOrInterfaceDeclaration clazz, AnalysisContext context) {
        return Collections.emptyMap();
    }
}
