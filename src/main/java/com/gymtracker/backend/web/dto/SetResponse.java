package com.gymtracker.backend.web.dto;

import com.gymtracker.backend.domain.session.WorkoutSet;

import java.util.UUID;

public record SetResponse(UUID id, int setNumber, double weight, int reps, Integer rir, boolean warmup) {

    public static SetResponse from(WorkoutSet set) {
        return new SetResponse(set.getId(), set.getSetNumber(), set.getWeight(), set.getReps(), set.getRir(),
                set.isWarmup());
    }
}
