package com.gymtracker.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gymtracker.backend.domain.exercise.Exercise;
import com.gymtracker.backend.domain.exercise.ExerciseRepository;
import com.gymtracker.backend.domain.rest.ExerciseRestTime;
import com.gymtracker.backend.domain.rest.ExerciseRestTimeRepository;
import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RestTimeServiceTest {

    @Mock
    private ExerciseRestTimeRepository restTimeRepository;

    @Mock
    private ExerciseRepository exerciseRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @InjectMocks
    private RestTimeService service;

    private final UUID exerciseId = UUID.randomUUID();

    @Test
    void setRestTimeCreatesRowOnFirstUse() {
        Exercise squat = new Exercise();
        AppUser alice = new AppUser();
        when(restTimeRepository.findByAppUserUsernameAndExerciseId("alice", exerciseId))
                .thenReturn(Optional.empty());
        when(appUserRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(exerciseRepository.findById(exerciseId)).thenReturn(Optional.of(squat));
        when(restTimeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ExerciseRestTime restTime = service.setRestTime("alice", exerciseId, 240);

        assertThat(restTime.getRestSeconds()).isEqualTo(240);
        assertThat(restTime.getAppUser()).isSameAs(alice);
        assertThat(restTime.getExercise()).isSameAs(squat);
    }

    @Test
    void setRestTimeUpdatesExistingRow() {
        ExerciseRestTime existing = new ExerciseRestTime(new AppUser(), new Exercise(), 180);
        when(restTimeRepository.findByAppUserUsernameAndExerciseId("alice", exerciseId))
                .thenReturn(Optional.of(existing));

        service.setRestTime("alice", exerciseId, 300);

        assertThat(existing.getRestSeconds()).isEqualTo(300);
        verify(restTimeRepository, never()).save(any());
    }

    @Test
    void setRestTimeForUnknownExerciseIsNotFound() {
        when(restTimeRepository.findByAppUserUsernameAndExerciseId("alice", exerciseId))
                .thenReturn(Optional.empty());
        when(appUserRepository.findByUsername("alice")).thenReturn(Optional.of(new AppUser()));
        when(exerciseRepository.findById(exerciseId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setRestTime("alice", exerciseId, 120))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
        verify(restTimeRepository, never()).save(any());
    }

    @Test
    void resetRestTimeDeletesRow() {
        ExerciseRestTime existing = new ExerciseRestTime(new AppUser(), new Exercise(), 180);
        when(restTimeRepository.findByAppUserUsernameAndExerciseId("alice", exerciseId))
                .thenReturn(Optional.of(existing));

        service.resetRestTime("alice", exerciseId);

        verify(restTimeRepository).delete(existing);
    }

    @Test
    void resetRestTimeWithoutRowDoesNothing() {
        when(restTimeRepository.findByAppUserUsernameAndExerciseId("alice", exerciseId))
                .thenReturn(Optional.empty());

        service.resetRestTime("alice", exerciseId);

        verify(restTimeRepository, never()).delete(any());
    }
}
