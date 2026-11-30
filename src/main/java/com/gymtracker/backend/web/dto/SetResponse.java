package com.gymtracker.backend.web.dto;

import com.gymtracker.backend.domain.session.WorkoutSet;
import java.time.LocalDateTime;
import java.util.UUID;

public record SetResponse(
        UUID id,
        int setNumber,
        double weight,
        int reps,
        Integer rir,
        boolean warmup,
        LocalDateTime loggedAt,
        boolean personalRecord) {

    public static SetResponse from(WorkoutSet set, boolean personalRecord) {
        return new SetResponse(
                set.getId(),
                set.getSetNumber(),
                set.getWeight(),
                set.getReps(),
                set.getRir(),
                set.isWarmup(),
                set.getLoggedAt(),
                personalRecord);
    }
}
