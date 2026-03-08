package io.testsmell.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SmellDetailTest {

    @Test
    void shouldCreateNoneDetail() {
        SmellDetail detail = SmellDetail.none();

        assertThat(detail.detected()).isFalse();
        assertThat(detail.count()).isZero();
        assertThat(detail.severity()).isEqualTo("INFO");
        assertThat(detail.locations()).isEmpty();
    }

    @Test
    void shouldCreateDetectedDetailWithInfoSeverityForSingleOccurrence() {
        SmellDetail detail = SmellDetail.detected(1, List.of(new Location(10, 2, "assertThat")));

        assertThat(detail.detected()).isTrue();
        assertThat(detail.count()).isEqualTo(1);
        assertThat(detail.severity()).isEqualTo("INFO");
    }

    @Test
    void shouldCreateDetectedDetailWithWarningSeverity() {
        SmellDetail detail = SmellDetail.detected(2, List.of());

        assertThat(detail.severity()).isEqualTo("WARNING");
    }

    @Test
    void shouldCreateDetectedDetailWithErrorSeverity() {
        SmellDetail detail = SmellDetail.detected(5, List.of());

        assertThat(detail.severity()).isEqualTo("ERROR");
    }

    @Test
    void shouldNormalizeSeverityToUppercase() {
        SmellDetail detail = new SmellDetail(true, 1, "warning", List.of());

        assertThat(detail.severity()).isEqualTo("WARNING");
    }

    @Test
    void shouldReturnNoneWhenDetectedFactoryReceivesNonPositiveCount() {
        SmellDetail detail = SmellDetail.detected(0);

        assertThat(detail).isEqualTo(SmellDetail.none());
    }

    @Test
    void shouldRejectNegativeCount() {
        assertThatThrownBy(() -> new SmellDetail(true, -1, "INFO", List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
