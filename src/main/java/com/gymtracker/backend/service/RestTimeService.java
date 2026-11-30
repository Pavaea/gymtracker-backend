package com.gymtracker.backend.service;

import com.gymtracker.backend.domain.exercise.Exercise;
import com.gymtracker.backend.domain.exercise.ExerciseRepository;
import com.gymtracker.backend.domain.rest.ExerciseRestTime;
import com.gymtracker.backend.domain.rest.ExerciseRestTimeRepository;
import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class RestTimeService {

    private final ExerciseRestTimeRepository restTimeRepository;
    private final ExerciseRepository exerciseRepository;
    private final AppUserRepository appUserRepository;

    public RestTimeService(
            ExerciseRestTimeRepository restTimeRepository,
            ExerciseRepository exerciseRepository,
            AppUserRepository appUserRepository) {
        this.restTimeRepository = restTimeRepository;
        this.exerciseRepository = exerciseRepository;
        this.appUserRepository = appUserRepository;
    }

    @Transactional(readOnly = true)
    public List<ExerciseRestTime> getRestTimes(String username) {
        return restTimeRepository.findByAppUserUsername(username);
    }

    public ExerciseRestTime setRestTime(String username, UUID exerciseId, int restSeconds) {
        return restTimeRepository
                .findByAppUserUsernameAndExerciseId(username, exerciseId)
                .map(restTime -> {
                    restTime.setRestSeconds(restSeconds);
                    return restTime;
                })
                .orElseGet(() -> restTimeRepository.save(
                        new ExerciseRestTime(findUser(username), findExercise(exerciseId), restSeconds)));
    }

    public void resetRestTime(String username, UUID exerciseId) {
        restTimeRepository
                .findByAppUserUsernameAndExerciseId(username, exerciseId)
                .ifPresent(restTimeRepository::delete);
    }

    private AppUser findUser(String username) {
        return appUserRepository
                .findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Exercise findExercise(UUID exerciseId) {
        return exerciseRepository
                .findById(exerciseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found"));
    }
}
