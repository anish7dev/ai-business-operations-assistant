package com.anish.ai_business_assistant.ai.action.scheduler;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionStatus;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import com.anish.ai_business_assistant.ai.action.executor.AiActionExecutor;
import com.anish.ai_business_assistant.ai.action.repository.AiActionRepository;
import com.anish.ai_business_assistant.ai.action.service.AiActionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        AiActionService.class,
        AiActionScheduler.class
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class AiActionSchedulerIntegrationTest {

    @Autowired
    private AiActionScheduler aiActionScheduler;

    @Autowired
    private AiActionRepository aiActionRepository;

    @MockitoBean
    private AiActionExecutor aiActionExecutor;

    private AiAction createAction(LocalDateTime expiresAt) {
        return AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                """
                {
                    "name": "Rahul",
                    "email": "rahul@example.com",
                    "company": "ABC",
                    "phone": "9999999999"
                }
                """,
                expiresAt
        );
    }

    @Test
    void shouldExpirePendingActionsAutomatically() {

        LocalDateTime now = LocalDateTime.now();

        AiAction expiredAction1 = createAction(now.minusMinutes(10));
        AiAction expiredAction2 = createAction(now.minusMinutes(5));
        AiAction validAction = createAction(now.plusMinutes(15));

        aiActionRepository.saveAllAndFlush(
                List.of(expiredAction1, expiredAction2, validAction)
        );

        // Invoke the scheduler method directly.
        aiActionScheduler.expirePendingActions();

        AiAction result1 = aiActionRepository.findById(
                expiredAction1.getId()
        ).orElseThrow();

        AiAction result2 = aiActionRepository.findById(
                expiredAction2.getId()
        ).orElseThrow();

        AiAction result3 = aiActionRepository.findById(
                validAction.getId()
        ).orElseThrow();

        assertEquals(AiActionStatus.EXPIRED, result1.getStatus());
        assertEquals(AiActionStatus.EXPIRED, result2.getStatus());
        assertEquals(AiActionStatus.PENDING, result3.getStatus());
    }

    @Test
    void shouldNotChangeAlreadyRejectedAction() {

        AiAction action = createAction(
                LocalDateTime.now().minusMinutes(10)
        );

        action.reject();

        AiAction savedAction = aiActionRepository.saveAndFlush(action);

        aiActionScheduler.expirePendingActions();

        AiAction result = aiActionRepository.findById(
                savedAction.getId()
        ).orElseThrow();

        assertEquals(AiActionStatus.REJECTED, result.getStatus());
    }
}