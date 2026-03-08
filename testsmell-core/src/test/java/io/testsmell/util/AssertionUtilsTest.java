package io.testsmell.util;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AssertionUtilsTest {

    @Test
    void shouldReturnFalseForNullAssertionCall() {
        assertThat(AssertionUtils.isAssertionCall(null)).isFalse();
    }

    @Test
    void shouldRecognizeJUnit4AssertionCall() {
        MethodCallExpr call = call("assertEquals(1, 1)", "assertEquals");

        assertThat(AssertionUtils.isAssertionCall(call)).isTrue();
    }

    @Test
    void shouldRecognizeJUnit5AssertionCall() {
        MethodCallExpr call = call("assertThrows(RuntimeException.class, () -> run())", "assertThrows");

        assertThat(AssertionUtils.isAssertionCall(call)).isTrue();
    }

    @Test
    void shouldRecognizeTestNgQualifiedAssertionCall() {
        MethodCallExpr call = call("org.testng.Assert.assertTrue(condition)", "assertTrue");

        assertThat(AssertionUtils.isAssertionCall(call)).isTrue();
    }

    @Test
    void shouldRecognizeHamcrestAssertionCall() {
        MethodCallExpr call = call(
                "org.hamcrest.MatcherAssert.assertThat(value, org.hamcrest.Matchers.is(1))",
                "assertThat"
        );

        assertThat(AssertionUtils.isAssertionCall(call)).isTrue();
    }

    @Test
    void shouldRecognizeAssertJTerminalCallAsAssertion() {
        MethodCallExpr call = call("assertThat(value).isEqualTo(10)", "isEqualTo");

        assertThat(AssertionUtils.isAssertionCall(call)).isTrue();
    }

    @Test
    void shouldNotTreatAssertJEntryMethodAsAssertionCall() {
        MethodCallExpr call = call("assertThat(value)", "assertThat");

        assertThat(AssertionUtils.isAssertionCall(call)).isFalse();
    }

    @Test
    void shouldRecognizeAssertJThrownByChainAsAssertion() {
        MethodCallExpr call = call(
                "assertThatThrownBy(() -> service.run()).isInstanceOf(RuntimeException.class)",
                "isInstanceOf"
        );

        assertThat(AssertionUtils.isAssertionCall(call)).isTrue();
    }

    @Test
    void shouldReturnFalseForNonAssertionCall() {
        MethodCallExpr call = call("service.execute()", "execute");

        assertThat(AssertionUtils.isAssertionCall(call)).isFalse();
    }

    @Test
    void shouldReturnFalseForScopedCallFromUnknownClass() {
        MethodCallExpr call = call("customAssert.assertEquals(1, 1)", "assertEquals");

        assertThat(AssertionUtils.isAssertionCall(call)).isFalse();
    }

    @Test
    void shouldRecognizeMatcherAssertScopedAssertThatWithSingleArgument() {
        MethodCallExpr call = call("org.hamcrest.MatcherAssert.assertThat(value)", "assertThat");

        assertThat(AssertionUtils.isAssertionCall(call)).isTrue();
    }

    @Test
    void shouldRecognizeAssertJChainWithQualifiedAssertionsScope() {
        MethodCallExpr call = call("org.assertj.core.api.Assertions.assertThat(value).isEqualTo(10)", "isEqualTo");

        assertThat(AssertionUtils.isAssertionCall(call)).isTrue();
    }

    @Test
    void shouldHandleNameExprScopeForAssertionRecognition() {
        MethodCallExpr call = call("Assert.assertTrue(condition)", "assertTrue");

        assertThat(AssertionUtils.isAssertionCall(call)).isTrue();
    }

    @Test
    void shouldHandleMethodCallScopeAndReturnFalseForUnknownAssertionClass() {
        MethodCallExpr call = call("factory().assertEquals(1, 1)", "assertEquals");

        assertThat(AssertionUtils.isAssertionCall(call)).isFalse();
    }

    @Test
    void shouldHandleThisScopeAndReturnFalseForUnknownAssertionClass() {
        MethodCallExpr call = call("this.assertEquals(1, 1)", "assertEquals");

        assertThat(AssertionUtils.isAssertionCall(call)).isFalse();
    }

    @Test
    void shouldDetectJUnit4MessageAsFirstArgument() {
        MethodCallExpr call = call("assertEquals(\"message\", expected, actual)", "assertEquals");

        assertThat(AssertionUtils.hasMessage(call)).isTrue();
    }

    @Test
    void shouldNotDetectMessageWhenJUnit4AssertionHasNoMessage() {
        MethodCallExpr call = call("assertEquals(expected, actual)", "assertEquals");

        assertThat(AssertionUtils.hasMessage(call)).isFalse();
    }

    @Test
    void shouldReturnFalseForNullWhenCheckingMessage() {
        assertThat(AssertionUtils.hasMessage(null)).isFalse();
    }

    @Test
    void shouldReturnFalseWhenCheckingMessageForNonAssertionCall() {
        MethodCallExpr call = call("service.execute()", "execute");

        assertThat(AssertionUtils.hasMessage(call)).isFalse();
    }

    @Test
    void shouldDetectJUnit5MessageAsLastStringArgument() {
        MethodCallExpr call = call("assertEquals(expected, actual, \"message\")", "assertEquals");

        assertThat(AssertionUtils.hasMessage(call)).isTrue();
    }

    @Test
    void shouldDetectJUnit5MessageAsSupplier() {
        MethodCallExpr call = call("assertTrue(condition, () -> \"message\")", "assertTrue");

        assertThat(AssertionUtils.hasMessage(call)).isTrue();
    }

    @Test
    void shouldDetectJUnit5MessageAsMethodReferenceSupplier() {
        MethodCallExpr call = call("assertTrue(condition, helper::message)", "assertTrue");

        assertThat(AssertionUtils.hasMessage(call)).isTrue();
    }

    @Test
    void shouldDetectJUnit5MessageAsSupplierObjectCreation() {
        MethodCallExpr call = call(
                "assertTrue(condition, new java.util.function.Supplier<String>() { public String get() { return \"msg\"; } })",
                "assertTrue"
        );

        assertThat(AssertionUtils.hasMessage(call)).isTrue();
    }

    @Test
    void shouldNotDetectMessageWhenLastArgumentIsNotStringOrSupplier() {
        MethodCallExpr call = call("assertTrue(condition, new Object())", "assertTrue");

        assertThat(AssertionUtils.hasMessage(call)).isFalse();
    }

    @Test
    void shouldDetectMessageWhenStringIsLastArgument() {
        MethodCallExpr call = call("assertTrue(condition, \"message\")", "assertTrue");

        assertThat(AssertionUtils.hasMessage(call)).isTrue();
    }

    @Test
    void shouldDetectJUnit4StyleMessageForAssertTrue() {
        MethodCallExpr call = call("assertTrue(\"message\", condition)", "assertTrue");

        assertThat(AssertionUtils.hasMessage(call)).isTrue();
    }

    @Test
    void shouldReturnFalseForFailWithoutArguments() {
        MethodCallExpr call = call("fail()", "fail");

        assertThat(AssertionUtils.hasMessage(call)).isFalse();
    }

    @Test
    void shouldReturnFalseForAssertThatWithoutReasonMessage() {
        MethodCallExpr call = call("assertThat(value, org.hamcrest.Matchers.is(1))", "assertThat");

        assertThat(AssertionUtils.hasMessage(call)).isFalse();
    }

    @Test
    void shouldDetectHamcrestReasonMessage() {
        MethodCallExpr call = call(
                "assertThat(\"reason\", value, org.hamcrest.Matchers.equalTo(1))",
                "assertThat"
        );

        assertThat(AssertionUtils.hasMessage(call)).isTrue();
    }

    @Test
    void shouldDetectAssertJDescriptionInChain() {
        MethodCallExpr call = call("assertThat(value).as(\"context\").isEqualTo(10)", "isEqualTo");

        assertThat(AssertionUtils.hasMessage(call)).isTrue();
    }

    @Test
    void shouldNotDetectMessageInAssertJChainWhenDescriptionIsMissing() {
        MethodCallExpr call = call("assertThat(value).isEqualTo(10)", "isEqualTo");

        assertThat(AssertionUtils.hasMessage(call)).isFalse();
    }

    @Test
    void shouldDetectTestNgMessageAsLastArgument() {
        MethodCallExpr call = call("org.testng.Assert.assertEquals(actual, expected, \"msg\")", "assertEquals");

        assertThat(AssertionUtils.hasMessage(call)).isTrue();
    }

    @Test
    void shouldReturnNormalizedMethodNameForAssertJChain() {
        MethodCallExpr call = call("assertThat(value).isEqualTo(10)", "isEqualTo");

        assertThat(AssertionUtils.getAssertionMethodName(call)).isEqualTo("assertThat.isEqualTo");
    }

    @Test
    void shouldReturnMethodNameForClassicAssertion() {
        MethodCallExpr call = call("assertEquals(1, 1)", "assertEquals");

        assertThat(AssertionUtils.getAssertionMethodName(call)).isEqualTo("assertEquals");
    }

    @Test
    void shouldReturnEmptyMethodNameWhenAssertionCallIsNull() {
        assertThat(AssertionUtils.getAssertionMethodName(null)).isEmpty();
    }

    @Test
    void shouldRecognizeAssertionClassByFqcn() {
        assertThat(AssertionUtils.isAssertionClass("org.junit.jupiter.api.Assertions")).isTrue();
    }

    @Test
    void shouldRecognizeAssertionClassBySimpleName() {
        assertThat(AssertionUtils.isAssertionClass("Assertions")).isTrue();
    }

    @Test
    void shouldReturnFalseForUnknownAssertionClass() {
        assertThat(AssertionUtils.isAssertionClass("com.example.CustomAssert")).isFalse();
    }

    @Test
    void shouldReturnFalseForBlankAssertionClass() {
        assertThat(AssertionUtils.isAssertionClass("   ")).isFalse();
    }

    private static MethodCallExpr call(String expression, String methodName) {
        Expression parsed = StaticJavaParser.parseExpression(expression);
        return parsed.findAll(MethodCallExpr.class).stream()
                .filter(methodCallExpr -> methodName.equals(methodCallExpr.getNameAsString()))
                .findFirst()
                .orElseThrow();
    }
}