package com.anish.ai_business_assistant.ai.action.repository;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


/*These repository methods will help us:
- Retrieve an action only if it has the expected status.
- Find pending actions that have expired.*/
public interface AiActionRepository extends JpaRepository<AiAction, Long> {

    Optional<AiAction> findByIdAndStatus(
            Long id,
            AiActionStatus status
    );

    List<AiAction> findAllByStatusAndExpiresAtBefore(
            AiActionStatus status,
            LocalDateTime currentTime
    );


    /*Why pessimistic locking?

    Imagine two approval requests arrive simultaneously for action ID 10.
    Without locking, both requests might read PENDING and create the same customer.
    With pessimistic locking, the second transaction waits until the first transaction completes. It then sees the updated status and cannot execute the operation again.*/

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
       SELECT a FROM AiAction a
       WHERE a.id = :id AND a.status = :status
       """)
    Optional<AiAction> findByIdAndStatusForUpdate(
            @Param("id") Long id,
            @Param("status") AiActionStatus status
    );


   /* Why use a database update query?

    Instead of retrieving every expired action and updating them individually, we let PostgreSQL update all matching records in one operation.
    The method returns the number of actions updated.*/

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
       UPDATE AiAction a
       SET a.status = :expiredStatus
       WHERE a.status = :pendingStatus
       AND a.expiresAt < :currentTime
       """)
    int expirePendingActions(
            @Param("pendingStatus") AiActionStatus pendingStatus,
            @Param("expiredStatus") AiActionStatus expiredStatus,
            @Param("currentTime") LocalDateTime currentTime
    );
}
