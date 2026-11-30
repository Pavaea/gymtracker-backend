package com.gymtracker.backend.web.dto;

import com.gymtracker.backend.domain.exercise.Exercise;

import java.util.UUID;

public record ExerciseResponse(UUID id, String name, String category, String muscleGroup) {

    public static ExerciseResponse from(Exercise exercise) {
        return new ExerciseResponse(exercise.getId(), exercise.getName(), exercise.getCategory(),
                exercise.getMuscleGroup());
    }
}
