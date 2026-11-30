package com.gymtracker.backend.domain.session;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, UUID> {
    List<WorkoutSession> findByAppUserUsernameOrderByStartTimeDesc(String username);

    boolean existsByAppUserUsernameAndEndTimeIsNull(String username);
}
