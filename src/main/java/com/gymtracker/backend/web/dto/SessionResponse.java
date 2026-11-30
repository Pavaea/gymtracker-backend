package com.gymtracker.backend.web.dto;

import com.gymtracker.backend.domain.session.WorkoutSession;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record SessionResponse(
        UUID id,
        LocalDateTime startTime,
        LocalDateTime endTime,
        long durationSeconds,
        double totalVolume,
        List<PerformedExerciseResponse> exercises) {

    public static SessionResponse from(WorkoutSession session, Set<UUID> recordSetIds) {
        return new SessionResponse(
                session.getId(),
                session.getStartTime(),
                session.getEndTime(),
                session.getDuration().toSeconds(),
                session.getTotalVolume(),
                session.getExercises().stream()
                        .map(pe -> PerformedExerciseResponse.from(pe, recordSetIds))
                        .toList());
    }
}
