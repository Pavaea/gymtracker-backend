package com.gymtracker.backend.service;

import com.gymtracker.backend.domain.exercise.Exercise;
import com.gymtracker.backend.domain.exercise.ExerciseRepository;
import com.gymtracker.backend.domain.exercise.Muscle;
import com.gymtracker.backend.domain.session.WorkoutSession;
import com.gymtracker.backend.domain.session.WorkoutSessionRepository;
import com.gymtracker.backend.domain.session.WorkoutSet;
import com.gymtracker.backend.domain.stats.E1rmCalculator;
import com.gymtracker.backend.web.dto.E1rmPointResponse;
import com.gymtracker.backend.web.dto.PersonalRecordResponse;
import com.gymtracker.backend.web.dto.PersonalRecordResponse.E1rmRecord;
import com.gymtracker.backend.web.dto.PersonalRecordResponse.LiftRecord;
import com.gymtracker.backend.web.dto.WeeklyStatsResponse;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class StatsService {

    private static final Comparator<Estimate> BY_E1RM_EARLIEST_FIRST = Comparator.comparingDouble(Estimate::e1rm)
            .thenComparing(e -> e.workSet().date(), Comparator.reverseOrder());

    private static final Comparator<WorkSet> BY_WEIGHT_EARLIEST_FIRST = Comparator.comparingDouble(
                    (WorkSet ws) -> ws.set().getWeight())
            .thenComparingInt(ws -> ws.set().getReps())
            .thenComparing(WorkSet::date, Comparator.reverseOrder());

    private final WorkoutSessionRepository sessionRepository;
    private final ExerciseRepository exerciseRepository;
    private final Clock clock;

    public StatsService(
            WorkoutSessionRepository sessionRepository, ExerciseRepository exerciseRepository, Clock clock) {
        this.sessionRepository = sessionRepository;
        this.exerciseRepository = exerciseRepository;
        this.clock = clock;
    }

    public List<PersonalRecordResponse> getPersonalRecords(String username) {
        Map<UUID, List<WorkSet>> setsByExercise = workSets(username)
                .collect(Collectors.groupingBy(ws -> ws.exercise().getId()));

        return setsByExercise.values().stream()
                .map(StatsService::toPersonalRecord)
                .sorted(Comparator.comparing(PersonalRecordResponse::exerciseName))
                .toList();
    }

    public List<E1rmPointResponse> getE1rmHistory(String username, UUID exerciseId) {
        if (!exerciseRepository.existsById(exerciseId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found");
        }
        Map<UUID, Optional<Estimate>> bestPerSession = workSets(username)
                .filter(ws -> ws.exercise().getId().equals(exerciseId))
                .flatMap(StatsService::estimate)
                .collect(Collectors.groupingBy(e -> e.workSet().sessionId(), Collectors.maxBy(BY_E1RM_EARLIEST_FIRST)));

        return bestPerSession.values().stream()
                .flatMap(Optional::stream)
                .sorted(Comparator.comparing(e -> e.workSet().date()))
                .map(e -> new E1rmPointResponse(
                        e.workSet().date(),
                        e.workSet().sessionId(),
                        e.e1rm(),
                        e.workSet().set().getWeight(),
                        e.workSet().set().getReps()))
                .toList();
    }

    public Set<UUID> getPersonalRecordSetIds(String username) {
        List<WorkoutSession> oldestFirst = sessionRepository
                .findByAppUserUsernameOrderByStartTimeDesc(username)
                .reversed();
        Map<UUID, Double> bestE1rmByExercise = new HashMap<>();
        Set<UUID> recordSetIds = new HashSet<>();
        for (WorkoutSession session : oldestFirst) {
            Set<UUID> trainedBefore = Set.copyOf(bestE1rmByExercise.keySet());
            workSets(session).flatMap(StatsService::estimate).forEach(estimate -> {
                UUID exerciseId = estimate.workSet().exercise().getId();
                Double best = bestE1rmByExercise.get(exerciseId);
                if (trainedBefore.contains(exerciseId) && estimate.e1rm() > best) {
                    recordSetIds.add(estimate.workSet().set().getId());
                }
                bestE1rmByExercise.merge(exerciseId, estimate.e1rm(), Math::max);
            });
        }
        return recordSetIds;
    }

    public List<WeeklyStatsResponse> getWeeklyStats(String username, int weeks) {
        LocalDate currentWeek = weekStart(LocalDate.now(clock));
        LocalDate firstWeek = currentWeek.minusWeeks(weeks - 1);
        Map<LocalDate, List<WorkSet>> setsByWeek = workSets(username)
                .filter(ws -> !ws.date().isBefore(firstWeek))
                .collect(Collectors.groupingBy(ws -> weekStart(ws.date())));

        return Stream.iterate(currentWeek, week -> week.minusWeeks(1))
                .limit(weeks)
                .map(week -> toWeeklyStats(week, setsByWeek.getOrDefault(week, List.of())))
                .toList();
    }

    private static WeeklyStatsResponse toWeeklyStats(LocalDate weekStart, List<WorkSet> sets) {
        double totalVolume =
                sets.stream().mapToDouble(ws -> ws.set().getVolume()).sum();
        Map<Muscle, Double> setsPerMuscle = new EnumMap<>(Muscle.class);
        for (WorkSet ws : sets) {
            ws.exercise().getPrimaryMuscles().forEach(m -> setsPerMuscle.merge(m, 1.0, Double::sum));
            ws.exercise().getSecondaryMuscles().forEach(m -> setsPerMuscle.merge(m, 0.5, Double::sum));
        }
        return new WeeklyStatsResponse(weekStart, totalVolume, sets.size(), setsPerMuscle);
    }

    private static LocalDate weekStart(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private static PersonalRecordResponse toPersonalRecord(List<WorkSet> sets) {
        Exercise exercise = sets.getFirst().exercise();
        E1rmRecord bestE1rm = sets.stream()
                .flatMap(StatsService::estimate)
                .max(BY_E1RM_EARLIEST_FIRST)
                .map(e -> new E1rmRecord(
                        e.e1rm(),
                        e.workSet().set().getWeight(),
                        e.workSet().set().getReps(),
                        e.workSet().date()))
                .orElse(null);
        LiftRecord heaviest = sets.stream()
                .max(BY_WEIGHT_EARLIEST_FIRST)
                .map(ws -> new LiftRecord(ws.set().getWeight(), ws.set().getReps(), ws.date()))
                .orElseThrow();
        return new PersonalRecordResponse(exercise.getId(), exercise.getName(), bestE1rm, heaviest);
    }

    private Stream<WorkSet> workSets(String username) {
        return sessionRepository.findByAppUserUsernameOrderByStartTimeDesc(username).stream()
                .flatMap(StatsService::workSets);
    }

    private static Stream<WorkSet> workSets(WorkoutSession session) {
        LocalDate date = session.getStartTime().toLocalDate();
        return session.getExercises().stream().flatMap(pe -> pe.getSets().stream()
                .filter(set -> !set.isWarmup())
                .map(set -> new WorkSet(date, session.getId(), pe.getExercise(), set)));
    }

    private static Stream<Estimate> estimate(WorkSet ws) {
        WorkoutSet set = ws.set();
        return E1rmCalculator.estimate(set.getWeight(), set.getReps(), set.getRir()).stream()
                .mapToObj(e1rm -> new Estimate(ws, e1rm));
    }

    record WorkSet(LocalDate date, UUID sessionId, Exercise exercise, WorkoutSet set) {}

    record Estimate(WorkSet workSet, double e1rm) {}
}
