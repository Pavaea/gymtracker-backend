package com.gymtracker.backend.domain.exercise;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ExerciseRepository extends JpaRepository<Exercise, UUID> {
    Optional<Exercise> findByName(String name);

    @EntityGraph(attributePaths = {"primaryMuscles", "secondaryMuscles"})
    List<Exercise> findAllByOrderByNameAsc();
}
