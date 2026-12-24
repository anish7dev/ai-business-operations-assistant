package com.anish.ai_business_assistant.ai.action.dto;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionStatus;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;

import java.time.LocalDateTime;

public record AiActionResponse(
        Long id,
        AiActionType actionType,
        AiActionStatus status,
        String payload,
        LocalDateTime createdAt,
        LocalDateTime expiresAt,
        LocalDateTime executedAt
) {
    public static AiActionResponse from(AiAction action) {
        return new AiActionResponse(
                action.getId(),
                action.getActionType(),
                action.getStatus(),
                action.getPayload(),
                action.getCreatedAt(),
                action.getExpiresAt(),
                action.getExecutedAt()
        );
    }
}
