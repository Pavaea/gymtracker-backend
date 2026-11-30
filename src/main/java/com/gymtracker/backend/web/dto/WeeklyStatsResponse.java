package com.gymtracker.backend.web.dto;

import com.gymtracker.backend.domain.exercise.Muscle;

import java.time.LocalDate;
import java.util.Map;

public record WeeklyStatsResponse(LocalDate weekStart, double totalVolume, int workSets,
                                  Map<Muscle, Double> setsPerMuscle) {
}
