package com.gymtracker.backend.domain.rest;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExerciseRestTimeRepository extends JpaRepository<ExerciseRestTime, UUID> {
    List<ExerciseRestTime> findByAppUserUsername(String username);

    Optional<ExerciseRestTime> findByAppUserUsernameAndExerciseId(String username, UUID exerciseId);
}
