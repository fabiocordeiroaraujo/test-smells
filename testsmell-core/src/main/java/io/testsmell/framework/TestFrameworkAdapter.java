package io.testsmell.framework;

import com.github.javaparser.ast.body.MethodDeclaration;

import java.util.Set;

/**
 * Adaptador para diferenças entre frameworks de teste.
 *
 * <p>Abstrai reconhecimento de métodos de teste/setup/teardown e classes
 * de assertion entre JUnit4, JUnit5 e TestNG.</p>
 */
public interface TestFrameworkAdapter {

    /**
     * @param methodDeclaration método candidato
     * @return {@code true} quando o método é de teste
     */
    boolean isTestMethod(MethodDeclaration methodDeclaration);

    /**
     * @param methodDeclaration método candidato
     * @return {@code true} quando o método é setup por teste
     */
    boolean isSetupMethod(MethodDeclaration methodDeclaration);

    /**
     * @param methodDeclaration método candidato
     * @return {@code true} quando o método é teardown por teste
     */
    boolean isTeardownMethod(MethodDeclaration methodDeclaration);

    /**
     * @param methodDeclaration método candidato
     * @return {@code true} quando o método está marcado como ignorado/desabilitado
     */
    boolean isIgnoredMethod(MethodDeclaration methodDeclaration);

    /**
     * @param methodDeclaration método candidato
     * @return {@code true} quando o método é setup em nível de classe
     */
    boolean isClassSetup(MethodDeclaration methodDeclaration);

    /**
     * @param methodDeclaration método candidato
     * @return {@code true} quando o método é teardown em nível de classe
     */
    boolean isClassTeardown(MethodDeclaration methodDeclaration);

    /**
     * @return nomes de classes de assertion reconhecidas
     */
    Set<String> getAssertionClassNames();

    /**
     * @return framework alvo do adaptador
     */
    TestFramework getFramework();
}
