package com.gymtracker.backend.domain.session;

import com.gymtracker.backend.domain.user.AppUser;
import jakarta.persistence.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
public class WorkoutSession {
    @Id
    @GeneratedValue
    private UUID id;

    @Transient
    private WorkoutFeedback feedback;

    @ManyToOne
    @JoinColumn(name = "app_user_id")
    private AppUser appUser;

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    @OneToMany(mappedBy = "workoutSession", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderInSession")
    private List<PerformedExercise> exercises = new ArrayList<>();

    public UUID getId() {
        return id;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public List<PerformedExercise> getExercises() {
        return exercises;
    }

    public WorkoutFeedback getFeedback() {
        return feedback;
    }

    public void setFeedback(WorkoutFeedback feedback) {
        this.feedback = feedback;
    }

    public AppUser getUser() {
        return appUser;
    }

    public void setUser(AppUser appUser) {
        this.appUser = appUser;
    }

    public void addExercise(PerformedExercise exercise) {
        exercise.setWorkoutSession(this);
        exercise.setOrderInSession(exercises.size() + 1);
        exercises.add(exercise);
    }

    public void close() {
        endTime = LocalDateTime.now();
    }

    public boolean isClosed() {
        return endTime != null;
    }

    public double getTotalVolume() {
        return exercises.stream()
                .mapToDouble(PerformedExercise::getVolume)
                .sum();
    }

    public Duration getDuration() {
        LocalDateTime end = isClosed() ? endTime : LocalDateTime.now();
        return Duration.between(startTime, end);
    }
}
