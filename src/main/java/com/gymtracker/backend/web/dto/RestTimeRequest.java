package com.gymtracker.backend.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record RestTimeRequest(@Min(0) @Max(900) int restSeconds) {
}
