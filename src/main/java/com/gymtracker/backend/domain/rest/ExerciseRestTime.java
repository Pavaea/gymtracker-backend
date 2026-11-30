package com.gymtracker.backend.domain.rest;

import com.gymtracker.backend.domain.exercise.Exercise;
import com.gymtracker.backend.domain.user.AppUser;
import jakarta.persistence.*;

import java.util.UUID;

@Entity
public class ExerciseRestTime {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "app_user_id")
    private AppUser appUser;

    @ManyToOne(optional = false)
    @JoinColumn(name = "exercise_id")
    private Exercise exercise;

    private int restSeconds;

    protected ExerciseRestTime() {
    }

    public ExerciseRestTime(AppUser appUser, Exercise exercise, int restSeconds) {
        this.appUser = appUser;
        this.exercise = exercise;
        this.restSeconds = restSeconds;
    }

    public UUID getId() {
        return id;
    }

    public AppUser getAppUser() {
        return appUser;
    }

    public Exercise getExercise() {
        return exercise;
    }

    public int getRestSeconds() {
        return restSeconds;
    }

    public void setRestSeconds(int restSeconds) {
        this.restSeconds = restSeconds;
    }
}
