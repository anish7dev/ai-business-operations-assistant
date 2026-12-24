package com.anish.ai_business_assistant.ai.action.service;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionStatus;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import com.anish.ai_business_assistant.ai.action.executor.AiActionExecutor;
import com.anish.ai_business_assistant.ai.action.repository.AiActionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AiActionServiceTest {

    @Mock
    private AiActionRepository aiActionRepository;


    /*Why are we mocking the executor?

    Creating an action should NOT execute it.
    Remember our business rule:
    Preparing an action and executing an action are two different operations.
    Therefore, we're mocking the executor so we can verify that it wasn't involved in action creation.*/
    @Mock
    private AiActionExecutor aiActionExecutor;

    @InjectMocks
    private AiActionService aiActionService;

    private String payload;

    @BeforeEach
    void setUp() {
        payload = """
                {
                    "name": "Amit Verma",
                    "email": "amit@example.com",
                    "company": "ABC Technologies",
                    "phone": "9876543210"
                }
                """;
    }

    @Test
    void shouldCreateActionWithPendingStatus() {

        LocalDateTime beforeCreation = LocalDateTime.now();

        /*Why are we using thenAnswer()?

        Normally, Mockito returns null for an unstubbed method returning an object.
        But our service does this:
            return aiActionRepository.save(action);
        We want the mocked repository to return the same action that the service passes to it.
        So:
        - any(AiAction.class) matches an action object.
        - invocation.getArgument(0) retrieves that object.
        - thenAnswer() returns it.*/
        when(aiActionRepository.save(any(AiAction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AiAction result = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                payload
        );

        LocalDateTime afterCreation = LocalDateTime.now();

        assertNotNull(result);

        assertEquals(AiActionType.CREATE_CUSTOMER, result.getActionType());

        assertEquals(AiActionStatus.PENDING, result.getStatus());

        assertEquals(payload, result.getPayload());

        assertNotNull(result.getExpiresAt());

        /*Why are we checking the expiry time using a range?

        Our service sets expiry approximately 15 minutes after creation.
        We capture the clock before and after execution because the exact execution time can vary slightly.
        Instead of comparing timestamps for exact equality, we check a reasonable time window.
        This makes the test reliable.*/
        assertTrue(
                result.getExpiresAt().isAfter(beforeCreation.plusMinutes(14)),
                "Action should expire approximately 15 minutes after creation"
        );

        assertTrue(
                result.getExpiresAt().isBefore(afterCreation.plusMinutes(16)),
                "Action expiry should not exceed the expected time window"
        );

        // It checks whether the repository's save() method was called.
//        when() defines what a mock should return.
//        verify() checks what actually happened.
        verify(aiActionRepository).save(any(AiAction.class));

        verifyNoInteractions(aiActionExecutor);
    }

    @Test
    void shouldApproveAndExecutePendingAction() {

        // Arrange
        Long actionId = 1L;

       /* Why are we creating an action directly?

        We're preparing an action in memory rather than saving it to PostgreSQL.
        This gives us complete control over its initial state.
        We deliberately set its expiry 15 minutes into the future so it won't be expired during the test.*/
        AiAction action = AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                payload,
                LocalDateTime.now().plusMinutes(15)
        );

        /*Why are we mocking findByIdAndStatusForUpdate()

        Your actual service uses this repository method to retrieve and lock the pending action.
        We're simulating a successful database lookup.
        The repository returns our prepared action.
        Important: This unit test does not actually test PostgreSQL's pessimistic locking.*/
        when(aiActionRepository.findByIdAndStatusForUpdate(
                actionId,
                AiActionStatus.PENDING
        )).thenReturn(java.util.Optional.of(action));

        when(aiActionRepository.save(any(AiAction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        aiActionService.approveAction(actionId);

        // Assert
        /*Why are we checking the final status?

        Remember that the action initially has PENDING status.
        After approval and successful execution, we expect EXECUTED.
        This assertion verifies that the entity's state transition worked.*/
        assertEquals(AiActionStatus.EXECUTED, action.getStatus());

        assertNotNull(action.getExecutedAt());

        /*Why verify the executor?

        We don't want an action to become EXECUTED without actually invoking the business executor.
        We're checking that the executor received the exact action being approved*/
        verify(aiActionExecutor).execute(action);

        verify(aiActionRepository).save(action);
    }

    @Test
    void shouldNotMarkActionExecutedWhenExecutionFails() {

        // Arrange
        Long actionId = 1L;

        AiAction action = AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                payload,
                LocalDateTime.now().plusMinutes(15)
        );

        when(aiActionRepository.findByIdAndStatusForUpdate(
                actionId,
                AiActionStatus.PENDING
        )).thenReturn(Optional.of(action));

        // For void methods, Mockito provides doThrow() to simulate an exception.
        doThrow(new RuntimeException("Customer creation failed"))
                .when(aiActionExecutor)
                .execute(action);

        // Act & Assert
        assertThrows(
                RuntimeException.class,
                () -> aiActionService.approveAction(actionId)
        );

        // Verify
        assertEquals(AiActionStatus.APPROVED, action.getStatus());

        assertNull(action.getExecutedAt());

        verify(aiActionExecutor).execute(action);

        verify(aiActionRepository, never()).save(any(AiAction.class));
    }

    @Test
    void shouldRejectPendingAction() {
        // Arrange
        Long actionId = 1L;

        AiAction action = AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                payload,
                LocalDateTime.now().plusMinutes(15)
        );

        when(aiActionRepository.findByIdAndStatus(
                actionId, AiActionStatus.PENDING
        )).thenReturn(Optional.of(action));

        when(aiActionRepository.save(any(AiAction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        AiAction result = aiActionService.rejectAction(actionId);

        // Assert
        assertEquals(AiActionStatus.REJECTED, result.getStatus());

        verify(aiActionRepository).findByIdAndStatus(
                actionId, AiActionStatus.PENDING
        );

        verify(aiActionRepository).save(action);

        verifyNoInteractions(aiActionExecutor);
    }

    @Test
    void shouldNotApproveExpiredAction() {
        // Arrange
        Long actionId = 1L;

        AiAction action = AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                payload,
                LocalDateTime.now().minusMinutes(5)
        );

        when(aiActionRepository.findByIdAndStatusForUpdate(
                actionId, AiActionStatus.PENDING
        )).thenReturn(Optional.of(action));

        // Act & Assert
        assertThrows(IllegalStateException.class,
                () -> aiActionService.approveAction(actionId));

        assertEquals(AiActionStatus.PENDING, action.getStatus());

        verifyNoInteractions(aiActionExecutor);
        verify(aiActionRepository, never()).save(any(AiAction.class));
    }

    @Test
    void shouldExpirePendingActions() {
        // Arrange
        when(aiActionRepository.expirePendingActions(
                eq(AiActionStatus.PENDING),
                eq(AiActionStatus.EXPIRED),
                any(LocalDateTime.class)
        )).thenReturn(2);

        // Act
        int expiredCount = aiActionService.expirePendingActions();

        // Assert
        assertEquals(2, expiredCount);

        verify(aiActionRepository).expirePendingActions(
                eq(AiActionStatus.PENDING),
                eq(AiActionStatus.EXPIRED),
                any(LocalDateTime.class)
        );

        verifyNoInteractions(aiActionExecutor);
    }
}
