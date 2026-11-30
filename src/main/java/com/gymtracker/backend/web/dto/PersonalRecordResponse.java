package com.gymtracker.backend.web.dto;

import java.time.LocalDate;
import java.util.UUID;

public record PersonalRecordResponse(UUID exerciseId, String exerciseName, E1rmRecord bestE1rm, LiftRecord heaviest) {

    public record E1rmRecord(double value, double weight, int reps, LocalDate date) {
    }

    public record LiftRecord(double weight, int reps, LocalDate date) {
    }
}
