package com.gymtracker.backend;

import com.gymtracker.backend.domain.exercise.Exercise;
import com.gymtracker.backend.domain.exercise.ExerciseRepository;
import com.gymtracker.backend.domain.session.PerformedExercise;
import com.gymtracker.backend.domain.session.WorkoutSession;
import com.gymtracker.backend.domain.session.WorkoutSessionRepository;
import com.gymtracker.backend.domain.session.WorkoutSet;
import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import com.gymtracker.backend.domain.user.Role;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class DemoDataLoader implements CommandLineRunner {

    static final String USERNAME = "demo";
    static final String PASSWORD = "demo1234";
    private static final int WEEKS = 6;
    private static final LocalTime START = LocalTime.of(18, 0);

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private record Lift(String exercise, double startWeight, double weeklyIncrease, int sets, int reps) {}

    private static final List<List<Lift>> DAYS = List.of(
            List.of(
                    new Lift("Back Squat", 120, 2.5, 3, 5),
                    new Lift("Bench Press", 85, 2.5, 3, 5),
                    new Lift("Barbell Row", 70, 2.5, 3, 8)),
            List.of(
                    new Lift("Deadlift", 160, 5, 1, 5),
                    new Lift("Overhead Press", 52.5, 1.25, 3, 5),
                    new Lift("Weighted Pull-Up", 10, 1.25, 3, 6)),
            List.of(
                    new Lift("Back Squat", 110, 2.5, 3, 6),
                    new Lift("Paused Bench Press", 75, 2.5, 3, 4),
                    new Lift("Romanian Deadlift", 100, 2.5, 3, 8)));

    private final AppUserRepository userRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DemoDataLoader(
            AppUserRepository userRepository,
            ExerciseRepository exerciseRepository,
            WorkoutSessionRepository sessionRepository,
            PasswordEncoder passwordEncoder,
            Clock clock) {
        this.userRepository = userRepository;
        this.exerciseRepository = exerciseRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.findByUsername(USERNAME).isPresent()) {
            return;
        }
        AppUser demo = new AppUser();
        demo.setUsername(USERNAME);
        demo.setPasswordHash(passwordEncoder.encode(PASSWORD));
        demo.setRole(Role.USER);
        userRepository.save(demo);

        LocalDate today = LocalDate.now(clock);
        LocalDate firstMonday =
                today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(WEEKS);
        int count = 0;
        for (int week = 0; week < WEEKS; week++) {
            for (int day = 0; day < DAYS.size(); day++) {
                LocalDate date = firstMonday.plusWeeks(week).plusDays(day * 2L);
                if (date.isBefore(today)) {
                    sessionRepository.save(session(demo, date.atTime(START), DAYS.get(day), week));
                    count++;
                }
            }
        }
        log.info("Created demo user '{}' with {} workouts", USERNAME, count);
    }

    private WorkoutSession session(AppUser user, LocalDateTime start, List<Lift> lifts, int week) {
        WorkoutSession session = new WorkoutSession();
        session.setUser(user);
        session.setStartTime(start);
        LocalDateTime time = start;
        for (Lift lift : lifts) {
            PerformedExercise performed = new PerformedExercise();
            performed.setExercise(exercise(lift.exercise()));
            session.addExercise(performed);
            double weight = lift.startWeight() + lift.weeklyIncrease() * week;
            time = time.plusMinutes(4);
            performed.addSet(set(weight * 0.5, lift.reps(), null, true, time));
            for (int i = 0; i < lift.sets(); i++) {
                time = time.plusMinutes(3);
                performed.addSet(set(weight, lift.reps(), i == lift.sets() - 1 ? 1 : 2, false, time));
            }
        }
        session.setEndTime(time.plusMinutes(5));
        return session;
    }

    private Exercise exercise(String name) {
        return exerciseRepository
                .findByName(name)
                .orElseThrow(() -> new IllegalStateException("Seed exercise missing: " + name));
    }

    private static WorkoutSet set(double weight, int reps, Integer rir, boolean warmup, LocalDateTime loggedAt) {
        WorkoutSet set = new WorkoutSet();
        set.setWeight(Math.round(weight / 2.5) * 2.5);
        set.setReps(reps);
        set.setRir(rir);
        set.setWarmup(warmup);
        set.setLoggedAt(loggedAt);
        return set;
    }
}
