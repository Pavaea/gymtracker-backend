package com.gymtracker.backend.service;

import com.gymtracker.backend.domain.exercise.Exercise;
import com.gymtracker.backend.domain.exercise.ExerciseRepository;
import com.gymtracker.backend.domain.session.PerformedExercise;
import com.gymtracker.backend.domain.session.WorkoutSession;
import com.gymtracker.backend.domain.session.WorkoutSessionRepository;
import com.gymtracker.backend.domain.session.WorkoutSet;
import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class WorkoutSessionService {

    private final WorkoutSessionRepository sessionRepository;
    private final ExerciseRepository exerciseRepository;
    private final AppUserRepository appUserRepository;

    public WorkoutSessionService(
            WorkoutSessionRepository sessionRepository,
            ExerciseRepository exerciseRepository,
            AppUserRepository appUserRepository) {
        this.sessionRepository = sessionRepository;
        this.exerciseRepository = exerciseRepository;
        this.appUserRepository = appUserRepository;
    }

    public WorkoutSession startSession(String username) {
        if (sessionRepository.existsByAppUserUsernameAndEndTimeIsNull(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Another session is still open");
        }
        AppUser user = appUserRepository
                .findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        WorkoutSession session = new WorkoutSession();
        session.setUser(user);
        session.setStartTime(LocalDateTime.now());
        return sessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public List<WorkoutSession> getSessions(String username) {
        return sessionRepository.findByAppUserUsernameOrderByStartTimeDesc(username);
    }

    @Transactional(readOnly = true)
    public WorkoutSession getSession(String username, UUID sessionId) {
        return findOwnedSession(username, sessionId);
    }

    public WorkoutSession addExercise(String username, UUID sessionId, UUID exerciseId) {
        WorkoutSession session = findOpenSession(username, sessionId);
        Exercise exercise = exerciseRepository
                .findById(exerciseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found"));

        PerformedExercise performedExercise = new PerformedExercise();
        performedExercise.setExercise(exercise);
        session.addExercise(performedExercise);
        return session;
    }

    public WorkoutSession addSet(
            String username,
            UUID sessionId,
            UUID performedExerciseId,
            double weight,
            int reps,
            Integer rir,
            boolean warmup) {
        WorkoutSession session = findOpenSession(username, sessionId);
        PerformedExercise performedExercise = findPerformedExercise(session, performedExerciseId);

        WorkoutSet set = new WorkoutSet();
        set.setWeight(weight);
        set.setReps(reps);
        set.setRir(rir);
        set.setWarmup(warmup);
        set.setLoggedAt(LocalDateTime.now());
        performedExercise.addSet(set);
        return session;
    }

    public WorkoutSession deleteSet(String username, UUID sessionId, UUID performedExerciseId, UUID setId) {
        WorkoutSession session = findOpenSession(username, sessionId);
        PerformedExercise performedExercise = findPerformedExercise(session, performedExerciseId);
        WorkoutSet set = performedExercise.getSets().stream()
                .filter(s -> s.getId().equals(setId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Set not found"));

        performedExercise.removeSet(set);
        return session;
    }

    public WorkoutSession closeSession(String username, UUID sessionId) {
        WorkoutSession session = findOpenSession(username, sessionId);
        session.close();
        return session;
    }

    private WorkoutSession findOwnedSession(String username, UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .filter(session -> session.getUser().getUsername().equals(username))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
    }

    private WorkoutSession findOpenSession(String username, UUID sessionId) {
        WorkoutSession session = findOwnedSession(username, sessionId);
        if (session.isClosed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Session is already closed");
        }
        return session;
    }

    private PerformedExercise findPerformedExercise(WorkoutSession session, UUID performedExerciseId) {
        return session.getExercises().stream()
                .filter(e -> e.getId().equals(performedExerciseId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found in session"));
    }
}
