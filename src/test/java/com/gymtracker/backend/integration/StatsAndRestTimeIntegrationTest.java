package com.gymtracker.backend.integration;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StatsAndRestTimeIntegrationTest extends IntegrationTest {

    private String token;
    private String bench;

    @BeforeEach
    void setUp() throws Exception {
        token = tokenForNewUser();
        bench = exerciseId(token, "Bench Press");
    }

    @Test
    void statsReflectTheLoggedWorkout() throws Exception {
        String sessionId = startSession(token);
        String performed = addExercise(token, sessionId, bench);
        addSet(token, sessionId, performed, "{\"weight\":140,\"reps\":1,\"warmup\":true}");
        addSet(token, sessionId, performed, "{\"weight\":100,\"reps\":5,\"rir\":2}");
        addSet(token, sessionId, performed, "{\"weight\":105,\"reps\":3}");
        closeSession(token, sessionId);

        mvc.perform(auth(get("/api/stats/prs"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].bestE1rm.value").value(123.5))
                .andExpect(jsonPath("$[0].heaviest.weight").value(105.0));

        mvc.perform(auth(get("/api/stats/exercises/{id}/e1rm", bench), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sessionId").value(sessionId));

        mvc.perform(auth(get("/api/stats/weekly").param("weeks", "2"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].workSets").value(2))
                .andExpect(jsonPath("$[0].setsPerMuscle.CHEST").value(2.0))
                .andExpect(jsonPath("$[0].setsPerMuscle.TRICEPS").value(1.0))
                .andExpect(jsonPath("$[1].workSets").value(0));
    }

    @Test
    void setBeatingAnEarlierSessionIsMarkedAsRecord() throws Exception {
        String first = startSession(token);
        addSet(token, first, addExercise(token, first, bench), "{\"weight\":100,\"reps\":5}");
        closeSession(token, first);

        String second = startSession(token);
        String performed = addExercise(token, second, bench);
        addSet(token, second, performed, "{\"weight\":100,\"reps\":5}");
        addSet(token, second, performed, "{\"weight\":105,\"reps\":5}");

        mvc.perform(auth(get("/api/sessions/{id}", second), token))
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(false))
                .andExpect(jsonPath("$.exercises[0].sets[1].personalRecord").value(true));
    }

    @Test
    void weeksOutOfRangeIsBadRequest() throws Exception {
        mvc.perform(auth(get("/api/stats/weekly").param("weeks", "53"), token)).andExpect(status().isBadRequest());
    }

    @Test
    void restTimeCanBeSetChangedAndReset() throws Exception {
        String body = "{\"restSeconds\":%d}";
        mvc.perform(json(put("/api/rest-times/{id}", bench), token, body.formatted(240)))
                .andExpect(status().isOk());
        mvc.perform(json(put("/api/rest-times/{id}", bench), token, body.formatted(300)))
                .andExpect(status().isOk());

        mvc.perform(auth(get("/api/rest-times"), token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].exerciseId").value(bench))
                .andExpect(jsonPath("$[0].restSeconds").value(300));

        mvc.perform(auth(delete("/api/rest-times/{id}", bench), token)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/rest-times"), token)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void restTimesArePerUser() throws Exception {
        mvc.perform(json(put("/api/rest-times/{id}", bench), token, "{\"restSeconds\":240}"))
                .andExpect(status().isOk());

        mvc.perform(auth(get("/api/rest-times"), tokenForNewUser())).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void restTimeForUnknownExerciseIsNotFound() throws Exception {
        mvc.perform(json(put("/api/rest-times/{id}", UUID.randomUUID()), token, "{\"restSeconds\":60}"))
                .andExpect(status().isNotFound());
    }
}
