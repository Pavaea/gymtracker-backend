package com.gymtracker.backend.web.dto;

import static com.gymtracker.backend.domain.exercise.Muscle.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.gymtracker.backend.domain.exercise.Equipment;
import com.gymtracker.backend.domain.exercise.Exercise;
import com.gymtracker.backend.domain.exercise.MovementPattern;
import org.junit.jupiter.api.Test;

class ExerciseResponseTest {

    @Test
    void mapsAllFieldsWithMusclesInFixedOrder() {
        Exercise bench = new Exercise();
        bench.setName("Bench Press");
        bench.setEquipment(Equipment.BARBELL);
        bench.setMovementPattern(MovementPattern.HORIZONTAL_PUSH);
        bench.getPrimaryMuscles().add(CHEST);
        bench.getSecondaryMuscles().add(TRICEPS);
        bench.getSecondaryMuscles().add(SHOULDERS);

        ExerciseResponse response = ExerciseResponse.from(bench);

        assertThat(response.name()).isEqualTo("Bench Press");
        assertThat(response.equipment()).isEqualTo(Equipment.BARBELL);
        assertThat(response.movementPattern()).isEqualTo(MovementPattern.HORIZONTAL_PUSH);
        assertThat(response.primaryMuscles()).containsExactly(CHEST);
        assertThat(response.secondaryMuscles()).containsExactly(SHOULDERS, TRICEPS);
    }

    @Test
    void exerciseWithoutLibraryDataMapsToEmptyFields() {
        Exercise custom = new Exercise();
        custom.setName("Custom Lift");

        ExerciseResponse response = ExerciseResponse.from(custom);

        assertThat(response.equipment()).isNull();
        assertThat(response.movementPattern()).isNull();
        assertThat(response.primaryMuscles()).isEmpty();
        assertThat(response.secondaryMuscles()).isEmpty();
    }
}
