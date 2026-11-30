package com.gymtracker.backend.domain.stats;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class E1rmCalculatorTest {

    @Test
    void singleRepToFailureIsTheWeightItself() {
        assertThat(E1rmCalculator.estimate(200, 1, null)).hasValue(200);
    }

    @Test
    void usesEpleyRoundedToHalfKilo() {
        assertThat(E1rmCalculator.estimate(100, 5, null)).hasValue(116.5);
    }

    @Test
    void addsRepsInReserveToReps() {
        assertThat(E1rmCalculator.estimate(100, 5, 2)).hasValue(123.5);
    }

    @Test
    void singleWithRepsInReserveIsEstimated() {
        assertThat(E1rmCalculator.estimate(180, 1, 1)).hasValue(192);
    }

    @Test
    void skipsSetsAboveTenEffectiveReps() {
        assertThat(E1rmCalculator.estimate(60, 10, 0)).hasValue(80);
        assertThat(E1rmCalculator.estimate(60, 8, 3)).isEmpty();
    }
}
