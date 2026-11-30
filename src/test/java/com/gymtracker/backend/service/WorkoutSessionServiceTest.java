package com.gymtracker.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gymtracker.backend.domain.exercise.Exercise;
import com.gymtracker.backend.domain.exercise.ExerciseRepository;
import com.gymtracker.backend.domain.session.PerformedExercise;
import com.gymtracker.backend.domain.session.WorkoutSession;
import com.gymtracker.backend.domain.session.WorkoutSessionRepository;
import com.gymtracker.backend.domain.session.WorkoutSet;
import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class WorkoutSessionServiceTest {

    @Mock
    private WorkoutSessionRepository sessionRepository;

    @Mock
    private ExerciseRepository exerciseRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @InjectMocks
    private WorkoutSessionService service;

    private final UUID sessionId = UUID.randomUUID();
    private AppUser alice;

    @BeforeEach
    void setUp() {
        alice = new AppUser();
        alice.setUsername("alice");
    }

    @Test
    void startSessionSetsUserAndStartTime() {
        when(sessionRepository.existsByAppUserUsernameAndEndTimeIsNull("alice")).thenReturn(false);
        when(appUserRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(sessionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        WorkoutSession session = service.startSession("alice");

        assertThat(session.getUser()).isSameAs(alice);
        assertThat(session.getStartTime()).isNotNull();
        assertThat(session.isClosed()).isFalse();
    }

    @Test
    void startSessionFailsWhileAnotherSessionIsOpen() {
        when(sessionRepository.existsByAppUserUsernameAndEndTimeIsNull("alice")).thenReturn(true);

        assertStatus(() -> service.startSession("alice"), HttpStatus.CONFLICT);
        verify(sessionRepository, never()).save(any());
    }

    @Test
    void sessionOfAnotherUserIsNotFound() {
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(openSession()));

        assertStatus(() -> service.getSession("bob", sessionId), HttpStatus.NOT_FOUND);
    }

    @Test
    void closedSessionCannotBeChanged() {
        WorkoutSession session = openSession();
        session.close();
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));

        assertStatus(() -> service.addExercise("alice", sessionId, UUID.randomUUID()), HttpStatus.CONFLICT);
        assertStatus(() -> service.closeSession("alice", sessionId), HttpStatus.CONFLICT);
    }

    @Test
    void addExerciseFailsForUnknownExercise() {
        UUID exerciseId = UUID.randomUUID();
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(openSession()));
        when(exerciseRepository.findById(exerciseId)).thenReturn(Optional.empty());

        assertStatus(() -> service.addExercise("alice", sessionId, exerciseId), HttpStatus.NOT_FOUND);
    }

    @Test
    void addSetFailsForExerciseNotInSession() {
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(openSession()));

        assertStatus(
                () -> service.addSet("alice", sessionId, UUID.randomUUID(), 100, 5, null, false), HttpStatus.NOT_FOUND);
    }

    @Test
    void addSetStoresWarmUpFlagAndLogTime() {
        WorkoutSession session = openSession();
        PerformedExercise squat = new PerformedExercise();
        squat.setExercise(new Exercise());
        session.addExercise(squat);
        UUID performedExerciseId = UUID.randomUUID();
        ReflectionTestUtils.setField(squat, "id", performedExerciseId);
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));

        service.addSet("alice", sessionId, performedExerciseId, 60, 5, null, true);

        WorkoutSet set = squat.getSets().get(0);
        assertThat(set.isWarmup()).isTrue();
        assertThat(set.getWeight()).isEqualTo(60);
        assertThat(set.getLoggedAt()).isNotNull();
    }

    @Test
    void closeSessionSetsEndTime() {
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(openSession()));

        WorkoutSession session = service.closeSession("alice", sessionId);

        assertThat(session.isClosed()).isTrue();
    }

    private WorkoutSession openSession() {
        WorkoutSession session = new WorkoutSession();
        session.setUser(alice);
        session.setStartTime(LocalDateTime.now().minusMinutes(10));
        return session;
    }

    private static void assertStatus(Runnable call, HttpStatus status) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(status);
    }
}
