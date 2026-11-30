package com.gymtracker.backend.web;

import com.gymtracker.backend.domain.session.WorkoutSession;
import com.gymtracker.backend.service.StatsService;
import com.gymtracker.backend.service.WorkoutSessionService;
import com.gymtracker.backend.web.dto.AddExerciseRequest;
import com.gymtracker.backend.web.dto.AddSetRequest;
import com.gymtracker.backend.web.dto.SessionResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sessions")
public class WorkoutSessionController {

    private final WorkoutSessionService sessionService;
    private final StatsService statsService;

    public WorkoutSessionController(WorkoutSessionService sessionService, StatsService statsService) {
        this.sessionService = sessionService;
        this.statsService = statsService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse startSession(@AuthenticationPrincipal User user) {
        return toResponse(user, sessionService.startSession(user.getUsername()));
    }

    @GetMapping
    public List<SessionResponse> getSessions(@AuthenticationPrincipal User user) {
        Set<UUID> recordSetIds = statsService.getPersonalRecordSetIds(user.getUsername());
        return sessionService.getSessions(user.getUsername()).stream()
                .map(session -> SessionResponse.from(session, recordSetIds))
                .toList();
    }

    @GetMapping("/{sessionId}")
    public SessionResponse getSession(@AuthenticationPrincipal User user, @PathVariable UUID sessionId) {
        return toResponse(user, sessionService.getSession(user.getUsername(), sessionId));
    }

    @PostMapping("/{sessionId}/exercises")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse addExercise(
            @AuthenticationPrincipal User user,
            @PathVariable UUID sessionId,
            @Valid @RequestBody AddExerciseRequest request) {
        return toResponse(user, sessionService.addExercise(user.getUsername(), sessionId, request.exerciseId()));
    }

    @PostMapping("/{sessionId}/exercises/{performedExerciseId}/sets")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse addSet(
            @AuthenticationPrincipal User user,
            @PathVariable UUID sessionId,
            @PathVariable UUID performedExerciseId,
            @Valid @RequestBody AddSetRequest request) {
        return toResponse(
                user,
                sessionService.addSet(
                        user.getUsername(),
                        sessionId,
                        performedExerciseId,
                        request.weight(),
                        request.reps(),
                        request.rir(),
                        request.warmup()));
    }

    @DeleteMapping("/{sessionId}/exercises/{performedExerciseId}/sets/{setId}")
    public SessionResponse deleteSet(
            @AuthenticationPrincipal User user,
            @PathVariable UUID sessionId,
            @PathVariable UUID performedExerciseId,
            @PathVariable UUID setId) {
        return toResponse(user, sessionService.deleteSet(user.getUsername(), sessionId, performedExerciseId, setId));
    }

    @PostMapping("/{sessionId}/close")
    public SessionResponse closeSession(@AuthenticationPrincipal User user, @PathVariable UUID sessionId) {
        return toResponse(user, sessionService.closeSession(user.getUsername(), sessionId));
    }

    private SessionResponse toResponse(User user, WorkoutSession session) {
        return SessionResponse.from(session, statsService.getPersonalRecordSetIds(user.getUsername()));
    }
}
