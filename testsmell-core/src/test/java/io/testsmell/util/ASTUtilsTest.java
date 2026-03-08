package io.testsmell.util;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ASTUtilsTest {

    @Test
    void shouldReturnZeroWhenCountingStatementsForNullMethod() {
        assertThat(ASTUtils.countStatements(null)).isZero();
    }

    @Test
    void shouldCountExecutableStatementsIgnoringBlocksAndEmptyStatements() {
        MethodDeclaration method = methodFromClass("""
                class Sample {
                    void sample() {
                        int value = 1;
                        ;
                        if (value > 0) {
                            service.run();
                        }
                    }
                }
                """, "sample");

        assertThat(ASTUtils.countStatements(method)).isEqualTo(3);
    }

    @Test
    void shouldReturnZeroWhenMethodHasNoBody() {
        MethodDeclaration method = methodFromClass("""
                abstract class Sample {
                    abstract void sample();
                }
                """, "sample");

        assertThat(ASTUtils.countStatements(method)).isZero();
    }

    @Test
    void shouldDetectAnnotationBySimpleName() {
        MethodDeclaration method = methodFromClass("""
                class Sample {
                    @Test
                    void sample() {}
                }
                """, "sample");

        assertThat(ASTUtils.hasAnnotation(method, "Test")).isTrue();
    }

    @Test
    void shouldDetectAnnotationByFullyQualifiedName() {
        MethodDeclaration method = methodFromClass("""
                class Sample {
                    @org.junit.jupiter.api.Test
                    void sample() {}
                }
                """, "sample");

        assertThat(ASTUtils.hasAnnotation(method, "org.junit.jupiter.api.Test")).isTrue();
    }

    @Test
    void shouldReturnFalseWhenAnnotationIsNotPresent() {
        MethodDeclaration method = methodFromClass("""
                class Sample {
                    @BeforeEach
                    void sample() {}
                }
                """, "sample");

        assertThat(ASTUtils.hasAnnotation(method, "Test", "org.junit.Test")).isFalse();
    }

    @Test
    void shouldReturnFalseForNullMethodWhenCheckingAnnotations() {
        assertThat(ASTUtils.hasAnnotation(null, "Test")).isFalse();
    }

    @Test
    void shouldReturnFalseWhenAllProvidedAnnotationNamesAreBlankOrNull() {
        MethodDeclaration method = methodFromClass("""
                class Sample {
                    @Test
                    void sample() {}
                }
                """, "sample");

        assertThat(ASTUtils.hasAnnotation(method, "  ", null)).isFalse();
    }

    @Test
    void shouldReturnAllMethodCallsFromMethodBody() {
        MethodDeclaration method = methodFromClass("""
                class Sample {
                    void sample() {
                        first();
                        if (ready()) {
                            second();
                        }
                    }
                }
                """, "sample");

        List<String> methodCallNames = ASTUtils.getMethodCalls(method).stream()
                .map(MethodCallExpr::getNameAsString)
                .toList();

        assertThat(methodCallNames).containsExactlyInAnyOrder("first", "ready", "second");
    }

    @Test
    void shouldReturnEmptyMethodCallsForNullMethod() {
        assertThat(ASTUtils.getMethodCalls(null)).isEmpty();
    }

    @Test
    void shouldReturnFieldAccessesAndNameExpressions() {
        MethodDeclaration method = methodFromClass("""
                class Sample {
                    int counter;
                    Object service;

                    void sample() {
                        this.counter = value;
                        this.service.toString();
                    }
                }
                """, "sample");

        List<Expression> accesses = ASTUtils.getFieldAccesses(method);

        assertThat(accesses).isNotEmpty();
        assertThat(accesses.stream().map(Expression::toString))
                .contains("this.counter", "this.service", "value");
    }

    @Test
    void shouldReturnEmptyFieldAccessesForNullMethod() {
        assertThat(ASTUtils.getFieldAccesses(null)).isEmpty();
    }

    @Test
    void shouldHandleFieldAccessSortingWhenExpressionsDoNotHavePositions() {
        MethodDeclaration methodDeclaration = new MethodDeclaration();
        methodDeclaration.setType("void");
        methodDeclaration.setName("sample");
        BlockStmt body = new BlockStmt();
        body.addStatement(new ExpressionStmt(new NameExpr("value")));
        methodDeclaration.setBody(body);

        List<Expression> accesses = ASTUtils.getFieldAccesses(methodDeclaration);

        assertThat(accesses).extracting(Expression::toString).containsExactly("value");
    }

    @Test
    void shouldDetectControlFlowStructures() {
        MethodDeclaration method = methodFromClass("""
                class Sample {
                    void sample() {
                        if (ready()) {
                            execute();
                        }
                    }
                }
                """, "sample");

        assertThat(ASTUtils.containsControlFlow(method)).isTrue();
    }

    @Test
    void shouldReturnFalseWhenMethodHasNoControlFlow() {
        MethodDeclaration method = methodFromClass("""
                class Sample {
                    void sample() {
                        execute();
                    }
                }
                """, "sample");

        assertThat(ASTUtils.containsControlFlow(method)).isFalse();
    }

    @Test
    void shouldReturnFalseForControlFlowCheckWhenMethodIsNull() {
        assertThat(ASTUtils.containsControlFlow(null)).isFalse();
    }

    @Test
    void shouldExtractOnlyProductionMethodCalls() {
        MethodDeclaration testMethod = methodFromClass("""
                class SampleTest {
                    void sample() {
                        calculate();
                        helper();
                        sut.persist();
                    }
                }
                """, "sample");

        CompilationUnit production = StaticJavaParser.parse("""
                class Sample {
                    void calculate() {}
                    void persist() {}
                }
                """);

        List<String> productionCalls = ASTUtils.extractProductionMethodCalls(testMethod, production).stream()
                .map(MethodCallExpr::getNameAsString)
                .toList();

        assertThat(productionCalls).containsExactlyInAnyOrder("calculate", "persist");
    }

    @Test
    void shouldReturnEmptyProductionMethodCallsWhenProductionUnitIsNull() {
        MethodDeclaration testMethod = methodFromClass("""
                class SampleTest {
                    void sample() {
                        calculate();
                    }
                }
                """, "sample");

        assertThat(ASTUtils.extractProductionMethodCalls(testMethod, null)).isEmpty();
    }

    @Test
    void shouldReturnEmptyProductionMethodCallsWhenProductionHasNoMethods() {
        MethodDeclaration testMethod = methodFromClass("""
                class SampleTest {
                    void sample() {
                        calculate();
                    }
                }
                """, "sample");
        CompilationUnit production = StaticJavaParser.parse("class Sample {} ");

        assertThat(ASTUtils.extractProductionMethodCalls(testMethod, production)).isEmpty();
    }

    private static MethodDeclaration methodFromClass(String classSource, String methodName) {
        CompilationUnit compilationUnit = StaticJavaParser.parse(classSource);
        return compilationUnit.findFirst(MethodDeclaration.class,
                        methodDeclaration -> methodName.equals(methodDeclaration.getNameAsString()))
                .orElseThrow();
    }
}