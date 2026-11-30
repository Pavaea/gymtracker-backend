package com.gymtracker.backend.domain.stats;

import java.util.OptionalDouble;

public final class E1rmCalculator {

    static final int MAX_EFFECTIVE_REPS = 10;

    private E1rmCalculator() {
    }

    public static OptionalDouble estimate(double weight, int reps, Integer rir) {
        int effectiveReps = reps + (rir == null ? 0 : rir);
        if (reps < 1 || effectiveReps > MAX_EFFECTIVE_REPS) {
            return OptionalDouble.empty();
        }
        double e1rm = effectiveReps == 1 ? weight : weight * (1 + effectiveReps / 30.0);
        return OptionalDouble.of(Math.round(e1rm * 2) / 2.0);
    }
}
