package com.anish.ai_business_assistant.ai.action.repository;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionStatus;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
public class AiActionRepositoryTest {

    @Autowired
    private AiActionRepository aiActionRepository;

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
    void shouldSaveAndRetrieveAction() {

        AiAction action = createAction(
                LocalDateTime.now().plusMinutes(15)
        );

        AiAction savedAction = aiActionRepository.saveAndFlush(action);

        assertNotNull(savedAction.getId());
        assertEquals(AiActionStatus.PENDING, savedAction.getStatus());

        Optional<AiAction> result =
                aiActionRepository.findById(savedAction.getId());

        assertTrue(result.isPresent());
        assertEquals(
                AiActionType.CREATE_CUSTOMER,
                result.get().getActionType()
        );
    }

    @Test
    void shouldFindActionByIdAndStatus() {

        AiAction savedAction = aiActionRepository.saveAndFlush(
                createAction(LocalDateTime.now().plusMinutes(15))
        );

        Optional<AiAction> result =
                aiActionRepository.findByIdAndStatus(
                        savedAction.getId(),
                        AiActionStatus.PENDING
                );

        assertTrue(result.isPresent());
        assertEquals(AiActionStatus.PENDING, result.get().getStatus());
    }

    @Test
    void shouldFindActionUsingPessimisticLock() {

        AiAction savedAction = aiActionRepository.saveAndFlush(
                createAction(LocalDateTime.now().plusMinutes(15))
        );

        Optional<AiAction> result =
                aiActionRepository.findByIdAndStatusForUpdate(
                        savedAction.getId(),
                        AiActionStatus.PENDING
                );

        assertTrue(result.isPresent());
        assertEquals(savedAction.getId(), result.get().getId());
    }

    @Test
    void shouldFindExpiredPendingActions() {

        LocalDateTime now = LocalDateTime.now();

        AiAction expiredAction = createAction(now.minusMinutes(5));
        AiAction validAction = createAction(now.plusMinutes(15));

        aiActionRepository.saveAllAndFlush(
                List.of(expiredAction, validAction)
        );

        List<AiAction> expiredActions =
                aiActionRepository.findAllByStatusAndExpiresAtBefore(
                        AiActionStatus.PENDING,
                        now
                );

        assertEquals(1, expiredActions.size());
        assertEquals(
                expiredAction.getId(),
                expiredActions.get(0).getId()
        );
    }

    @Test
    void shouldBulkExpirePendingActions() {

        LocalDateTime now = LocalDateTime.now();

        AiAction expiredAction1 = createAction(now.minusMinutes(10));
        AiAction expiredAction2 = createAction(now.minusMinutes(5));
        AiAction validAction = createAction(now.plusMinutes(15));

        aiActionRepository.saveAllAndFlush(
                List.of(expiredAction1, expiredAction2, validAction)
        );

        int updatedCount = aiActionRepository.expirePendingActions(
                AiActionStatus.PENDING,
                AiActionStatus.EXPIRED,
                now
        );

        assertEquals(2, updatedCount);

        Optional<AiAction> firstAction =
                aiActionRepository.findById(expiredAction1.getId());

        Optional<AiAction> secondAction =
                aiActionRepository.findById(expiredAction2.getId());

        Optional<AiAction> thirdAction =
                aiActionRepository.findById(validAction.getId());

        assertEquals(
                AiActionStatus.EXPIRED,
                firstAction.orElseThrow().getStatus()
        );

        assertEquals(
                AiActionStatus.EXPIRED,
                secondAction.orElseThrow().getStatus()
        );

        assertEquals(
                AiActionStatus.PENDING,
                thirdAction.orElseThrow().getStatus()
        );
    }
}
