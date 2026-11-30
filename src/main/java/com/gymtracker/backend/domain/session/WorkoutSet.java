package com.gymtracker.backend.domain.session;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
public class WorkoutSet {
    @Id
    @GeneratedValue
    private UUID id;
    private int setNumber;
    private int reps;
    private double weight;
    private Integer rir;
    private boolean warmup;
    private LocalDateTime loggedAt;

    @ManyToOne
    @JoinColumn(name = "performed_exercise_id")
    private PerformedExercise performedExercise;

    public UUID getId() {
        return id;
    }

    public PerformedExercise getPerformedExercise() {
        return performedExercise;
    }

    public void setPerformedExercise(PerformedExercise performedExercise) {
        this.performedExercise = performedExercise;
    }

    public int getSetNumber() {
        return setNumber;
    }

    public void setSetNumber(int setNumber) {
        this.setNumber = setNumber;
    }

    public int getReps() {
        return reps;
    }

    public void setReps(int reps) {
        this.reps = reps;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    public Integer getRir() {
        return rir;
    }

    public void setRir(Integer rir) {
        this.rir = rir;
    }

    public boolean isWarmup() {
        return warmup;
    }

    public void setWarmup(boolean warmup) {
        this.warmup = warmup;
    }

    public LocalDateTime getLoggedAt() {
        return loggedAt;
    }

    public void setLoggedAt(LocalDateTime loggedAt) {
        this.loggedAt = loggedAt;
    }

    public double getVolume() {
        return reps * weight;
    }
}
