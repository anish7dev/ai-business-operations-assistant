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

import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AiActionService.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AiActionConcurrencyIntegrationTest {

    @Autowired
    private AiActionService aiActionService;

    @Autowired
    private AiActionRepository aiActionRepository;

    @MockitoBean
    private AiActionExecutor aiActionExecutor;

    @Test
    void shouldPreventConcurrentApprovalOfSameAction() throws Exception {

        // Arrange: Create one pending action.
        AiAction action = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                """
                {
                    "name": "Rahul",
                    "email": "rahul@example.com",
                    "company": "ABC",
                    "phone": "9999999999"
                }
                """
        );

        /*CountDownLatch
        This allows us to control the execution order.
        We deliberately pause the first request while it holds the database lock, then start the second request.*/

        CountDownLatch firstExecutionStarted = new CountDownLatch(1);
        CountDownLatch allowFirstExecutionToFinish = new CountDownLatch(1);
        CountDownLatch secondRequestStarted = new CountDownLatch(1);

        // Hold the first transaction while the second request starts.
        doAnswer(invocation -> {
            firstExecutionStarted.countDown();

            if (!allowFirstExecutionToFinish.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Test timed out");
            }

            return null;
        }).when(aiActionExecutor).execute(any(AiAction.class));

        // This creates two worker threads so we can simulate two requests happening concurrently.
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            // First approval request.
            Future<AiAction> firstRequest = executor.submit(
                    () -> aiActionService.approveAction(action.getId())
            );

            assertTrue(
                    firstExecutionStarted.await(5, TimeUnit.SECONDS),
                    "First execution did not start"
            );

            // Second approval request.
            Future<AiAction> secondRequest = executor.submit(() -> {
                secondRequestStarted.countDown();

                return aiActionService.approveAction(action.getId());
            });

            assertTrue(
                    secondRequestStarted.await(5, TimeUnit.SECONDS),
                    "Second request did not start"
            );

            // Give the second request time to reach the database lock.
            Thread.sleep(300);

            // Allow the first transaction to complete.
            allowFirstExecutionToFinish.countDown();

            // First request should succeed.
            AiAction firstResult = firstRequest.get(10, TimeUnit.SECONDS);

            assertEquals(
                    AiActionStatus.EXECUTED,
                    firstResult.getStatus()
            );

            // Second request should fail because the action is no longer PENDING.
            assertThrows(
                    ExecutionException.class,
                    () -> secondRequest.get(10, TimeUnit.SECONDS)
            );

        } finally {
            allowFirstExecutionToFinish.countDown();
            executor.shutdownNow();
        }

        // Verify executor was called only once.
        verify(aiActionExecutor, times(1)).execute(any(AiAction.class));

        // Verify final database state.
        AiAction finalAction = aiActionRepository.findById(action.getId())
                .orElseThrow();

        assertEquals(AiActionStatus.EXECUTED, finalAction.getStatus());
    }
}