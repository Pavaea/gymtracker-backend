package com.gymtracker.backend.web;

import com.gymtracker.backend.domain.exercise.ExerciseRepository;
import com.gymtracker.backend.web.dto.ExerciseResponse;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/exercises")
public class ExerciseController {

    private final ExerciseRepository exerciseRepository;

    public ExerciseController(ExerciseRepository exerciseRepository) {
        this.exerciseRepository = exerciseRepository;
    }

    @GetMapping
    public List<ExerciseResponse> getExercises() {
        return exerciseRepository.findAll(Sort.by("name")).stream()
                .map(ExerciseResponse::from)
                .toList();
    }
}
