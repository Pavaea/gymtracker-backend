package com.gymtracker.backend.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddExerciseRequest(@NotNull UUID exerciseId) {}
