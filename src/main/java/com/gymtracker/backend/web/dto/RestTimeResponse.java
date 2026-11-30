package com.gymtracker.backend.web.dto;

import com.gymtracker.backend.domain.rest.ExerciseRestTime;

import java.util.UUID;

public record RestTimeResponse(UUID exerciseId, int restSeconds) {

    public static RestTimeResponse from(ExerciseRestTime restTime) {
        return new RestTimeResponse(restTime.getExercise().getId(), restTime.getRestSeconds());
    }
}
