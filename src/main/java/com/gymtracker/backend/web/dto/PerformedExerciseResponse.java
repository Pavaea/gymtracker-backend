package com.gymtracker.backend.web.dto;

import com.gymtracker.backend.domain.session.PerformedExercise;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record PerformedExerciseResponse(
        UUID id, UUID exerciseId, String exerciseName, int orderInSession, double volume, List<SetResponse> sets) {

    public static PerformedExerciseResponse from(PerformedExercise performedExercise, Set<UUID> recordSetIds) {
        return new PerformedExerciseResponse(
                performedExercise.getId(),
                performedExercise.getExercise().getId(),
                performedExercise.getExercise().getName(),
                performedExercise.getOrderInSession(),
                performedExercise.getVolume(),
                performedExercise.getSets().stream()
                        .map(set -> SetResponse.from(set, recordSetIds.contains(set.getId())))
                        .toList());
    }
}
