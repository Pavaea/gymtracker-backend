package com.gymtracker.backend.domain.session;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class WorkoutSessionTest {

    @Test
    void totalVolumeSumsAllSetsOfAllExercises() {
        WorkoutSession session = new WorkoutSession();
        PerformedExercise squat = new PerformedExercise();
        PerformedExercise bench = new PerformedExercise();
        session.addExercise(squat);
        session.addExercise(bench);

        squat.addSet(set(140, 5));
        squat.addSet(set(150, 3));
        bench.addSet(set(100, 8));

        assertThat(squat.getVolume()).isEqualTo(1150);
        assertThat(bench.getVolume()).isEqualTo(800);
        assertThat(session.getTotalVolume()).isEqualTo(1950);
    }

    @Test
    void warmUpSetsAreExcludedFromVolume() {
        WorkoutSession session = new WorkoutSession();
        PerformedExercise squat = new PerformedExercise();
        session.addExercise(squat);
        WorkoutSet warmup = set(60, 5);
        warmup.setWarmup(true);
        squat.addSet(warmup);
        squat.addSet(set(140, 5));

        assertThat(warmup.getSetNumber()).isEqualTo(1);
        assertThat(squat.getVolume()).isEqualTo(700);
        assertThat(session.getTotalVolume()).isEqualTo(700);
    }

    @Test
    void emptySessionHasZeroVolume() {
        assertThat(new WorkoutSession().getTotalVolume()).isZero();
    }

    @Test
    void exercisesAndSetsAreNumberedInOrder() {
        WorkoutSession session = new WorkoutSession();
        PerformedExercise first = new PerformedExercise();
        PerformedExercise second = new PerformedExercise();
        session.addExercise(first);
        session.addExercise(second);
        WorkoutSet set1 = set(100, 5);
        WorkoutSet set2 = set(100, 5);
        first.addSet(set1);
        first.addSet(set2);

        assertThat(first.getOrderInSession()).isEqualTo(1);
        assertThat(second.getOrderInSession()).isEqualTo(2);
        assertThat(set2.getSetNumber()).isEqualTo(2);
        assertThat(set2.getPerformedExercise()).isSameAs(first);
    }

    @Test
    void removingASetRenumbersTheRemainingSets() {
        PerformedExercise exercise = new PerformedExercise();
        WorkoutSet set1 = set(100, 5);
        WorkoutSet set2 = set(110, 5);
        WorkoutSet set3 = set(120, 5);
        exercise.addSet(set1);
        exercise.addSet(set2);
        exercise.addSet(set3);

        exercise.removeSet(set1);

        assertThat(exercise.getSets()).containsExactly(set2, set3);
        assertThat(set2.getSetNumber()).isEqualTo(1);
        assertThat(set3.getSetNumber()).isEqualTo(2);
        assertThat(exercise.getVolume()).isEqualTo(1150);
    }

    @Test
    void durationOfClosedSessionIsStartToEnd() {
        WorkoutSession session = new WorkoutSession();
        LocalDateTime start = LocalDateTime.of(2026, 11, 30, 18, 0);
        session.setStartTime(start);
        session.setEndTime(start.plusMinutes(75));

        assertThat(session.isClosed()).isTrue();
        assertThat(session.getDuration()).isEqualTo(Duration.ofMinutes(75));
    }

    @Test
    void durationOfOpenSessionCountsUpToNow() {
        WorkoutSession session = new WorkoutSession();
        session.setStartTime(LocalDateTime.now().minusMinutes(30));

        assertThat(session.isClosed()).isFalse();
        assertThat(session.getDuration()).isBetween(Duration.ofMinutes(30), Duration.ofMinutes(31));
    }

    private static WorkoutSet set(double weight, int reps) {
        WorkoutSet set = new WorkoutSet();
        set.setWeight(weight);
        set.setReps(reps);
        return set;
    }
}
