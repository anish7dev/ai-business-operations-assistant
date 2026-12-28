package com.anish.ai_business_assistant.ai.tools;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionStatus;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import com.anish.ai_business_assistant.ai.action.service.AiActionService;
import com.anish.ai_business_assistant.customer.dto.CustomerRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerActionToolsTest {

    /*
    A. Why mock AiActionService?
        Because CustomerActionTools delegates action creation, approval and rejection to that service.
        We want to test whether the tool:
            - Sends the correct action type.
            - Sends the serialized payload.
            - Handles successful responses.
            - Handles service exceptions.
        The actual action lifecycle is already tested separately through our service and integration tests.
    */
    @Mock
    private AiActionService aiActionService;

    /*
    Why mock ObjectMapper?
        We want to isolate the tool's behaviour from JSON serialization internals.
        For the successful preparation test, we return a known JSON string and verify that it reaches AiActionService.
    */
    @Mock
    private ObjectMapper objectMapper;

    /*
        Why mock Validator?
            We explicitly control whether validation succeeds or fails.
            This lets us verify that invalid input prevents action creation.
            We aren't testing the validation annotations themselves here; those belong in separate validation tests if we need them.
    */
    @Mock
    private Validator validator;

    @InjectMocks
    private CustomerActionTools customerActionTools;


    @Test
    void prepareCustomerCreation_shouldCreatePendingAction_whenInputIsValid()
            throws Exception {

        AiAction action = mock(AiAction.class);

        when(validator.validate(any(CustomerRequest.class)))
                .thenReturn(Set.of());

        when(objectMapper.writeValueAsString(any(CustomerRequest.class)))
                .thenReturn("{\"name\":\"Rahul Sharma\"}");

        when(aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                "{\"name\":\"Rahul Sharma\"}"
        )).thenReturn(action);

        when(action.getId()).thenReturn(10L);

        String result = customerActionTools.prepareCustomerCreation(
                "Rahul Sharma",
                "rahul@example.com",
                "ABC Technologies",
                "9876543210"
        );

        assertTrue(result.contains("prepared successfully"));
        assertTrue(result.contains("Action ID: 10"));
        assertTrue(result.contains("Status: PENDING"));
        assertTrue(result.contains("customer has NOT been created"));
        assertTrue(result.contains("Explicit user approval is required"));

        verify(aiActionService).createAction(
                AiActionType.CREATE_CUSTOMER,
                "{\"name\":\"Rahul Sharma\"}"
        );
    }


    @Test
    void prepareCustomerCreation_shouldReturnValidationErrors_whenInputIsInvalid() {

        @SuppressWarnings("unchecked")
        ConstraintViolation<CustomerRequest> violation =
                mock(ConstraintViolation.class);

        when(violation.getMessage()).thenReturn("Email must be valid");

        when(validator.validate(any(CustomerRequest.class)))
                .thenReturn(Set.of(violation));

        String result = customerActionTools.prepareCustomerCreation(
                "Rahul Sharma",
                "invalid-email",
                "ABC Technologies",
                "9876543210"
        );

        assertTrue(result.contains("Unable to prepare customer creation request"));
        assertTrue(result.contains("Email must be valid"));

        verifyNoInteractions(objectMapper, aiActionService);
    }


    @Test
    void approveCustomerCreation_shouldReturnSuccessMessage_whenApprovalSucceeds() {

        AiAction action = mock(AiAction.class);

        when(aiActionService.approveAction(10L))
                .thenReturn(action);

        when(action.getId()).thenReturn(10L);
        when(action.getStatus()).thenReturn(AiActionStatus.EXECUTED);

        String result = customerActionTools.approveCustomerCreation(10L);

        assertEquals(
                "Customer creation completed successfully. Action ID: 10. Status: EXECUTED",
                result
        );

        verify(aiActionService).approveAction(10L);
    }


    @Test
    void approveCustomerCreation_shouldReturnErrorMessage_whenApprovalFails() {

        when(aiActionService.approveAction(10L))
                .thenThrow(new IllegalStateException("Action already expired"));

        String result = customerActionTools.approveCustomerCreation(10L);

        assertEquals(
                "Unable to execute customer creation: Action already expired",
                result
        );

        verify(aiActionService).approveAction(10L);
    }


    @Test
    void rejectCustomerCreation_shouldReturnSuccessMessage_whenRejectionSucceeds() {

        AiAction action = mock(AiAction.class);

        when(aiActionService.rejectAction(10L))
                .thenReturn(action);

        when(action.getId()).thenReturn(10L);

        String result = customerActionTools.rejectCustomerCreation(10L);

        assertEquals(
                "Customer creation request rejected. Action ID: 10",
                result
        );

        verify(aiActionService).rejectAction(10L);
    }


    @Test
    void rejectCustomerCreation_shouldReturnErrorMessage_whenRejectionFails() {

        when(aiActionService.rejectAction(10L))
                .thenThrow(new IllegalStateException("Action already executed"));

        String result = customerActionTools.rejectCustomerCreation(10L);

        assertEquals(
                "Unable to reject the request: Action already executed",
                result
        );

        verify(aiActionService).rejectAction(10L);
    }
}
