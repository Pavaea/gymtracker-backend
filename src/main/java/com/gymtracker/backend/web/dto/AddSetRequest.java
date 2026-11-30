package com.gymtracker.backend.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record AddSetRequest(
        @PositiveOrZero double weight,
        @Positive int reps,
        @Min(0) @Max(10) Integer rir,
        boolean warmup
) {}
