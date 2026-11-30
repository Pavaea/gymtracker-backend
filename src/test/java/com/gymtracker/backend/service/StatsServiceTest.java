package com.gymtracker.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.gymtracker.backend.domain.exercise.Exercise;
import com.gymtracker.backend.domain.exercise.ExerciseRepository;
import com.gymtracker.backend.domain.exercise.Muscle;
import com.gymtracker.backend.domain.session.PerformedExercise;
import com.gymtracker.backend.domain.session.WorkoutSession;
import com.gymtracker.backend.domain.session.WorkoutSessionRepository;
import com.gymtracker.backend.domain.session.WorkoutSet;
import com.gymtracker.backend.web.dto.E1rmPointResponse;
import com.gymtracker.backend.web.dto.PersonalRecordResponse;
import com.gymtracker.backend.web.dto.WeeklyStatsResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    private static final Clock THURSDAY = Clock.fixed(Instant.parse("2026-11-26T12:00:00Z"), ZoneOffset.UTC);

    @Mock
    private WorkoutSessionRepository sessionRepository;

    @Mock
    private ExerciseRepository exerciseRepository;

    private StatsService service;
    private final List<WorkoutSession> sessions = new ArrayList<>();
    private final Exercise bench = exercise("Bench Press", Set.of(Muscle.CHEST), Set.of(Muscle.TRICEPS));
    private final Exercise squat = exercise("Squat", Set.of(Muscle.QUADRICEPS, Muscle.GLUTES), Set.of());

    @BeforeEach
    void setUp() {
        service = new StatsService(sessionRepository, exerciseRepository, THURSDAY);
    }

    @Test
    void prsIgnoreWarmupsAndKeepTheEarliestOfEqualLifts() {
        WorkoutSession older = session(LocalDateTime.of(2026, 11, 2, 18, 0));
        addSet(older, bench, 100, 5, null, false);
        WorkoutSession newer = session(LocalDateTime.of(2026, 11, 9, 18, 0));
        addSet(newer, bench, 100, 5, null, false);
        addSet(newer, bench, 140, 1, null, true);
        givenSessions(newer, older);

        PersonalRecordResponse pr = service.getPersonalRecords("alice").getFirst();

        assertThat(pr.bestE1rm().value()).isEqualTo(116.5);
        assertThat(pr.bestE1rm().date()).isEqualTo(LocalDate.of(2026, 11, 2));
        assertThat(pr.heaviest().weight()).isEqualTo(100);
        assertThat(pr.heaviest().date()).isEqualTo(LocalDate.of(2026, 11, 2));
    }

    @Test
    void prsAreSortedByNameAndBestE1rmMayBeMissing() {
        WorkoutSession session = session(LocalDateTime.of(2026, 11, 2, 18, 0));
        addSet(session, squat, 140, 3, null, false);
        addSet(session, bench, 60, 15, null, false);
        givenSessions(session);

        List<PersonalRecordResponse> prs = service.getPersonalRecords("alice");

        assertThat(prs).extracting(PersonalRecordResponse::exerciseName).containsExactly("Bench Press", "Squat");
        assertThat(prs.getFirst().bestE1rm()).isNull();
        assertThat(prs.getFirst().heaviest().reps()).isEqualTo(15);
    }

    @Test
    void e1rmHistoryHasTheBestSetPerSessionOldestFirst() {
        WorkoutSession first = session(LocalDateTime.of(2026, 11, 2, 18, 0));
        addSet(first, bench, 100, 5, null, false);
        addSet(first, bench, 105, 3, 1, false);
        WorkoutSession second = session(LocalDateTime.of(2026, 11, 9, 18, 0));
        addSet(second, bench, 110, 3, null, false);
        addSet(second, squat, 200, 1, null, false);
        givenSessions(second, first);
        when(exerciseRepository.existsById(bench.getId())).thenReturn(true);

        List<E1rmPointResponse> history = service.getE1rmHistory("alice", bench.getId());

        assertThat(history).extracting(E1rmPointResponse::e1rm).containsExactly(119.0, 121.0);
        assertThat(history.getFirst().weight()).isEqualTo(105);
        assertThat(history.getFirst().sessionId()).isEqualTo(first.getId());
    }

    @Test
    void e1rmHistoryOfUnknownExerciseIsNotFound() {
        UUID unknown = UUID.randomUUID();
        when(exerciseRepository.existsById(unknown)).thenReturn(false);

        assertThatThrownBy(() -> service.getE1rmHistory("alice", unknown))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void weeklyStatsCountSecondaryMusclesAsHalfASet() {
        WorkoutSession monday = session(LocalDateTime.of(2026, 11, 23, 18, 0));
        addSet(monday, bench, 60, 10, null, true);
        addSet(monday, bench, 100, 5, null, false);
        addSet(monday, bench, 100, 5, null, false);
        addSet(monday, squat, 140, 5, null, false);
        givenSessions(monday);

        WeeklyStatsResponse week = service.getWeeklyStats("alice", 1).getFirst();

        assertThat(week.weekStart()).isEqualTo(LocalDate.of(2026, 11, 23));
        assertThat(week.workSets()).isEqualTo(3);
        assertThat(week.totalVolume()).isEqualTo(1700);
        assertThat(week.setsPerMuscle())
                .isEqualTo(Map.of(Muscle.CHEST, 2.0, Muscle.TRICEPS, 1.0, Muscle.QUADRICEPS, 1.0, Muscle.GLUTES, 1.0));
    }

    @Test
    void weeklyStatsAreNewestFirstWithEmptyWeeksAndNothingOlder() {
        WorkoutSession lastSunday = session(LocalDateTime.of(2026, 11, 22, 18, 0));
        addSet(lastSunday, squat, 100, 5, null, false);
        WorkoutSession tooOld = session(LocalDateTime.of(2026, 11, 8, 18, 0));
        addSet(tooOld, squat, 100, 5, null, false);
        givenSessions(lastSunday, tooOld);

        List<WeeklyStatsResponse> weeks = service.getWeeklyStats("alice", 2);

        assertThat(weeks)
                .extracting(WeeklyStatsResponse::weekStart)
                .containsExactly(LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 16));
        assertThat(weeks).extracting(WeeklyStatsResponse::workSets).containsExactly(0, 1);
    }

    @Test
    void noRecordsInTheFirstSessionOfAnExercise() {
        WorkoutSession first = session(LocalDateTime.of(2026, 11, 2, 18, 0));
        addSet(first, bench, 100, 5, null, false);
        addSet(first, bench, 110, 5, null, false);
        givenSessions(first);

        assertThat(service.getPersonalRecordSetIds("alice")).isEmpty();
    }

    @Test
    void setBeatingTheEarlierBestE1rmIsARecord() {
        WorkoutSession first = session(LocalDateTime.of(2026, 11, 2, 18, 0));
        addSet(first, bench, 100, 5, null, false);
        addSet(first, squat, 140, 5, null, false);
        WorkoutSession second = session(LocalDateTime.of(2026, 11, 9, 18, 0));
        addSet(second, bench, 140, 1, null, true);
        WorkoutSet equal = addSet(second, bench, 100, 5, null, false);
        WorkoutSet record = addSet(second, bench, 105, 5, null, false);
        WorkoutSet newExercise = addSet(second, deadlift(), 200, 5, null, false);
        WorkoutSet weaker = addSet(second, squat, 130, 5, null, false);
        givenSessions(second, first);

        assertThat(service.getPersonalRecordSetIds("alice"))
                .containsExactly(record.getId())
                .doesNotContain(equal.getId(), newExercise.getId(), weaker.getId());
    }

    private void givenSessions(WorkoutSession... newestFirst) {
        when(sessionRepository.findByAppUserUsernameOrderByStartTimeDesc("alice"))
                .thenReturn(List.of(newestFirst));
    }

    private static WorkoutSession session(LocalDateTime start) {
        WorkoutSession session = new WorkoutSession();
        ReflectionTestUtils.setField(session, "id", UUID.randomUUID());
        session.setStartTime(start);
        return session;
    }

    private static Exercise deadlift() {
        return exercise("Deadlift", Set.of(Muscle.HAMSTRINGS), Set.of());
    }

    private static Exercise exercise(String name, Set<Muscle> primary, Set<Muscle> secondary) {
        Exercise exercise = new Exercise();
        ReflectionTestUtils.setField(exercise, "id", UUID.randomUUID());
        exercise.setName(name);
        exercise.getPrimaryMuscles().addAll(primary);
        exercise.getSecondaryMuscles().addAll(secondary);
        return exercise;
    }

    private static WorkoutSet addSet(
            WorkoutSession session, Exercise exercise, double weight, int reps, Integer rir, boolean warmup) {
        PerformedExercise performed = session.getExercises().stream()
                .filter(pe -> pe.getExercise() == exercise)
                .findFirst()
                .orElseGet(() -> {
                    PerformedExercise pe = new PerformedExercise();
                    pe.setExercise(exercise);
                    session.addExercise(pe);
                    return pe;
                });
        WorkoutSet set = new WorkoutSet();
        ReflectionTestUtils.setField(set, "id", UUID.randomUUID());
        set.setWeight(weight);
        set.setReps(reps);
        set.setRir(rir);
        set.setWarmup(warmup);
        performed.addSet(set);
        return set;
    }
}
