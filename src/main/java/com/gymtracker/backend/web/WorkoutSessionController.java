package com.gymtracker.backend.web;

import com.gymtracker.backend.service.WorkoutSessionService;
import com.gymtracker.backend.web.dto.AddExerciseRequest;
import com.gymtracker.backend.web.dto.AddSetRequest;
import com.gymtracker.backend.web.dto.SessionResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sessions")
public class WorkoutSessionController {

    private final WorkoutSessionService sessionService;

    public WorkoutSessionController(WorkoutSessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse startSession(@AuthenticationPrincipal User user) {
        return SessionResponse.from(sessionService.startSession(user.getUsername()));
    }

    @GetMapping
    public List<SessionResponse> getSessions(@AuthenticationPrincipal User user) {
        return sessionService.getSessions(user.getUsername()).stream()
                .map(SessionResponse::from)
                .toList();
    }

    @GetMapping("/{sessionId}")
    public SessionResponse getSession(@AuthenticationPrincipal User user, @PathVariable UUID sessionId) {
        return SessionResponse.from(sessionService.getSession(user.getUsername(), sessionId));
    }

    @PostMapping("/{sessionId}/exercises")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse addExercise(@AuthenticationPrincipal User user,
                                       @PathVariable UUID sessionId,
                                       @Valid @RequestBody AddExerciseRequest request) {
        return SessionResponse.from(
                sessionService.addExercise(user.getUsername(), sessionId, request.exerciseId()));
    }

    @PostMapping("/{sessionId}/exercises/{performedExerciseId}/sets")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse addSet(@AuthenticationPrincipal User user,
                                  @PathVariable UUID sessionId,
                                  @PathVariable UUID performedExerciseId,
                                  @Valid @RequestBody AddSetRequest request) {
        return SessionResponse.from(sessionService.addSet(user.getUsername(), sessionId, performedExerciseId,
                request.weight(), request.reps(), request.rir(), request.warmup()));
    }

    @DeleteMapping("/{sessionId}/exercises/{performedExerciseId}/sets/{setId}")
    public SessionResponse deleteSet(@AuthenticationPrincipal User user,
                                     @PathVariable UUID sessionId,
                                     @PathVariable UUID performedExerciseId,
                                     @PathVariable UUID setId) {
        return SessionResponse.from(
                sessionService.deleteSet(user.getUsername(), sessionId, performedExerciseId, setId));
    }

    @PostMapping("/{sessionId}/close")
    public SessionResponse closeSession(@AuthenticationPrincipal User user, @PathVariable UUID sessionId) {
        return SessionResponse.from(sessionService.closeSession(user.getUsername(), sessionId));
    }
}
