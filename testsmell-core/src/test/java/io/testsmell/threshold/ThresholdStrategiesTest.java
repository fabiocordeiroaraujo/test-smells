package io.testsmell.threshold;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ThresholdStrategiesTest {

    @Test
    void shouldReturnDefaultThresholdValues() {
        ThresholdStrategy thresholds = new DefaultThresholds();

        assertThat(thresholds.getThreshold("assertionRoulette")).isEqualTo(1);
        assertThat(thresholds.getThreshold("conditionalTestLogic")).isZero();
        assertThat(thresholds.getThreshold("dependentTest")).isZero();
        assertThat(thresholds.getThreshold("eagerTest")).isEqualTo(1);
        assertThat(thresholds.getThreshold("exceptionHandling")).isZero();
        assertThat(thresholds.getThreshold("mysteryGuest")).isZero();
        assertThat(thresholds.getThreshold("printStatement")).isZero();
        assertThat(thresholds.getThreshold("resourceOptimism")).isZero();
        assertThat(thresholds.getThreshold("sensitiveEquality")).isZero();
        assertThat(thresholds.getThreshold("sleepyTest")).isZero();
        assertThat(thresholds.getThreshold("verboseTest")).isZero();
    }

    @Test
    void shouldNormalizeSmellNamesForDefaultThresholds() {
        ThresholdStrategy thresholds = new DefaultThresholds();

        assertThat(thresholds.getThreshold("Assertion Roulette")).isEqualTo(1);
        assertThat(thresholds.getThreshold("assertion_roulette")).isEqualTo(1);
    }

    @Test
    void shouldReturnSpadiniThresholdValues() {
        ThresholdStrategy thresholds = new SpadiniThresholds();

        assertThat(thresholds.getThreshold("assertionRoulette")).isEqualTo(3);
        assertThat(thresholds.getThreshold("conditionalTestLogic")).isZero();
        assertThat(thresholds.getThreshold("dependentTest")).isZero();
        assertThat(thresholds.getThreshold("eagerTest")).isEqualTo(4);
        assertThat(thresholds.getThreshold("exceptionHandling")).isZero();
        assertThat(thresholds.getThreshold("mysteryGuest")).isZero();
        assertThat(thresholds.getThreshold("printStatement")).isZero();
        assertThat(thresholds.getThreshold("resourceOptimism")).isZero();
        assertThat(thresholds.getThreshold("sensitiveEquality")).isZero();
        assertThat(thresholds.getThreshold("sleepyTest")).isZero();
        assertThat(thresholds.getThreshold("verboseTest")).isEqualTo(13);
    }

    @Test
    void shouldReturnZeroForUnknownSmells() {
        ThresholdStrategy defaults = new DefaultThresholds();
        ThresholdStrategy spadini = new SpadiniThresholds();

        assertThat(defaults.getThreshold("unknownSmell")).isZero();
        assertThat(spadini.getThreshold("unknownSmell")).isZero();
    }

    @Test
    void shouldReturnZeroForNullAndBlankInputs() {
        ThresholdStrategy defaults = new DefaultThresholds();
        ThresholdStrategy spadini = new SpadiniThresholds();

        assertThat(defaults.getThreshold(null)).isZero();
        assertThat(defaults.getThreshold(" ")).isZero();
        assertThat(spadini.getThreshold(null)).isZero();
        assertThat(spadini.getThreshold(" ")).isZero();
    }
}
