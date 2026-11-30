package com.gymtracker.backend.web.dto;

import com.gymtracker.backend.domain.exercise.Equipment;
import com.gymtracker.backend.domain.exercise.Exercise;
import com.gymtracker.backend.domain.exercise.MovementPattern;
import com.gymtracker.backend.domain.exercise.Muscle;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record ExerciseResponse(
        UUID id,
        String name,
        Equipment equipment,
        MovementPattern movementPattern,
        List<Muscle> primaryMuscles,
        List<Muscle> secondaryMuscles
) {

    public static ExerciseResponse from(Exercise exercise) {
        return new ExerciseResponse(
                exercise.getId(),
                exercise.getName(),
                exercise.getEquipment(),
                exercise.getMovementPattern(),
                sorted(exercise.getPrimaryMuscles()),
                sorted(exercise.getSecondaryMuscles())
        );
    }

    private static List<Muscle> sorted(Set<Muscle> muscles) {
        return muscles.stream().sorted().toList();
    }
}
