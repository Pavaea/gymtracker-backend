package com.gymtracker.backend.web.dto;

import java.time.LocalDate;
import java.util.UUID;

public record E1rmPointResponse(LocalDate date, UUID sessionId, double e1rm, double weight, int reps) {
}
