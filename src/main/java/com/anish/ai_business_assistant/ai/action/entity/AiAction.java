package com.anish.ai_business_assistant.ai.action.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_actions")
public class AiAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;            //Unique action identifier

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private AiActionType actionType;        // Operation requested, e.g. CREATE_CUSTOMER

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AiActionStatus status;          //	Current approval/execution state

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;                 //Proposed action details in JSON format

    @Column(nullable = false)
    private LocalDateTime createdAt;        // When the action was created

    @Column(nullable = false)
    private LocalDateTime expiresAt;        // When the approval request expires

    private LocalDateTime executedAt;       // When the operation was successfully executed

    protected AiAction() {
    }

    public static AiAction create(
            AiActionType actionType,
            String payload,
            LocalDateTime expiresAt) {

        AiAction action = new AiAction();

        action.actionType = actionType;
        action.status = AiActionStatus.PENDING;
        action.payload = payload;
        action.expiresAt = expiresAt;

        return action;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public AiActionType getActionType() {
        return actionType;
    }

    public AiActionStatus getStatus() {
        return status;
    }

    public String getPayload() {
        return payload;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }

    public void reject() {
        if (this.status != AiActionStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending actions can be rejected."
            );
        }

        this.status = AiActionStatus.REJECTED;
    }

    public void expire() {
        if (this.status != AiActionStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending actions can be expired."
            );
        }

        this.status = AiActionStatus.EXPIRED;
    }

    public void approve() {
        if (this.status != AiActionStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending actions can be approved."
            );
        }

        this.status = AiActionStatus.APPROVED;
    }

    public void markExecuted() {
        if (this.status != AiActionStatus.APPROVED) {
            throw new IllegalStateException(
                    "Only approved actions can be executed."
            );
        }

        this.status = AiActionStatus.EXECUTED;
        this.executedAt = LocalDateTime.now();
    }
}
