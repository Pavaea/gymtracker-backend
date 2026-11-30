package com.gymtracker.backend.domain.session;

import com.gymtracker.backend.domain.exercise.Exercise;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
public class PerformedExercise {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "exercise_id")
    private Exercise exercise;

    @ManyToOne(optional = false)
    @JoinColumn(name = "workout_session_id")
    private WorkoutSession workoutSession;

    @OneToMany(mappedBy = "performedExercise", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("setNumber")
    private List<WorkoutSet> sets = new ArrayList<>();

    private int orderInSession;

    public UUID getId() {
        return id;
    }

    public Exercise getExercise() {
        return exercise;
    }

    public void setExercise(Exercise exercise) {
        this.exercise = exercise;
    }

    public WorkoutSession getWorkoutSession() {
        return workoutSession;
    }

    public void setWorkoutSession(WorkoutSession workoutSession) {
        this.workoutSession = workoutSession;
    }

    public List<WorkoutSet> getSets() {
        return sets;
    }

    public int getOrderInSession() {
        return orderInSession;
    }

    public void setOrderInSession(int orderInSession) {
        this.orderInSession = orderInSession;
    }

    public void addSet(WorkoutSet set) {
        set.setPerformedExercise(this);
        set.setSetNumber(sets.size() + 1);
        sets.add(set);
    }

    public void removeSet(WorkoutSet set) {
        sets.remove(set);
        for (int i = 0; i < sets.size(); i++) {
            sets.get(i).setSetNumber(i + 1);
        }
    }

    public double getVolume() {
        return sets.stream()
                .filter(set -> !set.isWarmup())
                .mapToDouble(WorkoutSet::getVolume)
                .sum();
    }
}
