package com.gymtracker.backend.integration;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorkoutFlowIntegrationTest extends IntegrationTest {

    private String token;
    private String bench;

    @BeforeEach
    void setUp() throws Exception {
        token = tokenForNewUser();
        bench = exerciseId(token, "Bench Press");
    }

    @Test
    void loggedWorkoutIsStoredWithVolumeExcludingWarmups() throws Exception {
        String sessionId = startSession(token);
        String performed = addExercise(token, sessionId, bench);
        addSet(token, sessionId, performed, "{\"weight\":60,\"reps\":5,\"warmup\":true}");
        addSet(token, sessionId, performed, "{\"weight\":100,\"reps\":5,\"rir\":1}");
        addSet(token, sessionId, performed, "{\"weight\":100,\"reps\":5}");
        closeSession(token, sessionId);

        mvc.perform(auth(get("/api/sessions/{id}", sessionId), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endTime", notNullValue()))
                .andExpect(jsonPath("$.totalVolume").value(1000.0))
                .andExpect(jsonPath("$.exercises[0].sets", hasSize(3)))
                .andExpect(jsonPath("$.exercises[0].sets[0].warmup").value(true))
                .andExpect(jsonPath("$.exercises[0].sets[1].setNumber").value(2))
                .andExpect(jsonPath("$.exercises[0].sets[1].rir").value(1))
                .andExpect(jsonPath("$.exercises[0].sets[1].loggedAt", notNullValue()));
    }

    @Test
    void secondOpenSessionIsConflict() throws Exception {
        startSession(token);

        mvc.perform(auth(post("/api/sessions"), token)).andExpect(status().isConflict());
    }

    @Test
    void closedSessionCannotBeChanged() throws Exception {
        String sessionId = startSession(token);
        closeSession(token, sessionId);

        mvc.perform(json(
                        post("/api/sessions/{id}/exercises", sessionId),
                        token,
                        "{\"exerciseId\":\"%s\"}".formatted(bench)))
                .andExpect(status().isConflict());
    }

    @Test
    void sessionOfAnotherUserIsNotFound() throws Exception {
        String sessionId = startSession(token);

        mvc.perform(auth(get("/api/sessions/{id}", sessionId), tokenForNewUser()))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidSetIsBadRequest() throws Exception {
        String sessionId = startSession(token);
        String performed = addExercise(token, sessionId, bench);

        mvc.perform(json(
                        post("/api/sessions/{id}/exercises/{pe}/sets", sessionId, performed),
                        token,
                        "{\"weight\":100,\"reps\":0}"))
                .andExpect(status().isBadRequest());
    }
}
