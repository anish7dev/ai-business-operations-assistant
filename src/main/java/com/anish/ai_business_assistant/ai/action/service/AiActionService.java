package com.anish.ai_business_assistant.ai.action.service;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionStatus;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import com.anish.ai_business_assistant.ai.action.executor.AiActionExecutor;
import com.anish.ai_business_assistant.ai.action.repository.AiActionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AiActionService {

    private final AiActionRepository aiActionRepository;
    private final AiActionExecutor aiActionExecutor;

    public AiActionService(AiActionRepository aiActionRepository, AiActionExecutor aiActionExecutor) {
        this.aiActionRepository = aiActionRepository;
        this.aiActionExecutor = aiActionExecutor;
    }

    // Create a new pending action
    @Transactional
    public AiAction createAction(AiActionType actionType, String payload) {

        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(15);

        AiAction action = AiAction.create(
                actionType,
                payload,
                expiresAt
        );

        return aiActionRepository.save(action);
    }

    // Retrieve a pending action
    @Transactional(readOnly = true)
    public AiAction getPendingAction(Long actionId) {

        AiAction action = aiActionRepository
                .findByIdAndStatus(actionId, AiActionStatus.PENDING)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pending action not found with ID: " + actionId
                        )
                );

        if (action.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException(
                    "This action has expired. Please create a new request."
            );
        }

        return action;
    }

    // Approve a pending action
    @Transactional
    public AiAction approveAction(Long actionId) {

        AiAction action = getActionForUpdate(actionId);

        action.approve();

        // Execute the approved business operation
        aiActionExecutor.execute(action);

        // Mark the action as successfully executed
        action.markExecuted();

        return aiActionRepository.save(action);
    }

    // Reject a pending action
    @Transactional
    public AiAction rejectAction(Long actionId) {

        AiAction action = getPendingAction(actionId);

        action.reject();

        return aiActionRepository.save(action);
    }

    // Find expired pending actions
    @Transactional(readOnly = true)
    public List<AiAction> findExpiredActions() {

        return aiActionRepository.findAllByStatusAndExpiresAtBefore(
                AiActionStatus.PENDING,
                LocalDateTime.now()
        );
    }

    private AiAction getActionForUpdate(Long actionId) {

        AiAction action = aiActionRepository
                .findByIdAndStatusForUpdate(
                        actionId,
                        AiActionStatus.PENDING
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pending action not found with ID: " + actionId
                        )
                );

        if (action.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException(
                    "This action has expired. Please create a new request."
            );
        }

        return action;
    }

    // This keeps the database operation inside the service layer.
    @Transactional
    public int expirePendingActions() {

        return aiActionRepository.expirePendingActions(
                AiActionStatus.PENDING,
                AiActionStatus.EXPIRED,
                LocalDateTime.now()
        );
    }
}
