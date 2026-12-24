package com.anish.ai_business_assistant.ai.action.service;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionStatus;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import com.anish.ai_business_assistant.ai.action.executor.AiActionExecutor;
import com.anish.ai_business_assistant.ai.action.repository.AiActionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AiActionService.class)

/*This is particularly important for our rollback test.
Normally, @DataJpaTest wraps each test in its own transaction and rolls it back after completion.
But we want to test the transaction managed by AiActionService itself.*/

@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class AiActionServiceIntegrationTest {

    @Autowired
    private AiActionService aiActionService;

    @Autowired
    private AiActionRepository aiActionRepository;

    @MockitoBean
    private AiActionExecutor aiActionExecutor;

    private String createPayload() {
        return """
                {
                    "name": "Rahul",
                    "email": "rahul@example.com",
                    "company": "ABC",
                    "phone": "9999999999"
                }
                """;
    }

    @Test
    void shouldCreateAndPersistPendingAction() {

        AiAction action = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                createPayload()
        );

        assertNotNull(action.getId());
        assertEquals(AiActionStatus.PENDING, action.getStatus());

        AiAction savedAction = aiActionRepository.findById(action.getId())
                .orElseThrow();

        assertEquals(AiActionStatus.PENDING, savedAction.getStatus());
        assertEquals(AiActionType.CREATE_CUSTOMER, savedAction.getActionType());
    }

    @Test
    void shouldApproveAndExecuteAction() {

        AiAction action = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                createPayload()
        );

        AiAction approvedAction =
                aiActionService.approveAction(action.getId());

        assertEquals(AiActionStatus.EXECUTED, approvedAction.getStatus());
        assertNotNull(approvedAction.getExecutedAt());

        verify(aiActionExecutor, times(1)).execute(any(AiAction.class));

        AiAction savedAction = aiActionRepository.findById(action.getId())
                .orElseThrow();

        assertEquals(AiActionStatus.EXECUTED, savedAction.getStatus());
    }

    @Test
    void shouldRejectPendingAction() {

        AiAction action = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                createPayload()
        );

        AiAction rejectedAction =
                aiActionService.rejectAction(action.getId());

        assertEquals(AiActionStatus.REJECTED, rejectedAction.getStatus());

        verifyNoInteractions(aiActionExecutor);

        AiAction savedAction = aiActionRepository.findById(action.getId())
                .orElseThrow();

        assertEquals(AiActionStatus.REJECTED, savedAction.getStatus());
    }

    @Test
    void shouldNotApproveExpiredAction() {

        AiAction expiredAction = AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                createPayload(),
                LocalDateTime.now().minusMinutes(5)
        );

        AiAction savedAction =
                aiActionRepository.saveAndFlush(expiredAction);

        assertThrows(
                IllegalStateException.class,
                () -> aiActionService.approveAction(savedAction.getId())
        );

        AiAction result = aiActionRepository.findById(savedAction.getId())
                .orElseThrow();

        assertEquals(AiActionStatus.PENDING, result.getStatus());

        verifyNoInteractions(aiActionExecutor);
    }

    @Test
    void shouldRollbackActionStatusWhenExecutionFails() {

        AiAction action = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                createPayload()
        );

        doThrow(new RuntimeException("Execution failed"))
                .when(aiActionExecutor)
                .execute(any(AiAction.class));

        assertThrows(
                RuntimeException.class,
                () -> aiActionService.approveAction(action.getId())
        );

        // Fetch the action again from PostgreSQL.
        AiAction savedAction = aiActionRepository.findById(action.getId())
                .orElseThrow();

        assertEquals(AiActionStatus.PENDING, savedAction.getStatus());

        verify(aiActionExecutor, times(1)).execute(any(AiAction.class));
    }
}
