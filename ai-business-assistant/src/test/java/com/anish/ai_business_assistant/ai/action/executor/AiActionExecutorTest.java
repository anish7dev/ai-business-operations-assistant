package com.anish.ai_business_assistant.ai.action.executor;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import com.anish.ai_business_assistant.customer.dto.CustomerRequest;
import com.anish.ai_business_assistant.customer.service.CustomerService;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
public class AiActionExecutorTest {

    @Mock
    private CustomerService customerService;

    private ObjectMapper objectMapper;
    private Validator validator;
    private ValidatorFactory validatorFactory;

    private AiActionExecutor aiActionExecutor;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();

        aiActionExecutor = new AiActionExecutor(
                customerService,
                objectMapper,
                validator
        );
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }

    @Test
    void shouldExecuteCustomerCreationSuccessfully() {
        // Arrange
        String payload = """
                {
                    "name": "Amit Verma",
                    "email": "amit@example.com",
                    "company": "ABC Technologies",
                    "phone": "9876543210"
                }
                """;

        AiAction action = AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                payload,
                LocalDateTime.now().plusMinutes(15)
        );

        ArgumentCaptor<CustomerRequest> requestCaptor =
                ArgumentCaptor.forClass(CustomerRequest.class);

        // Act
        aiActionExecutor.execute(action);

        // Assert
        verify(customerService).createCustomer(requestCaptor.capture());

        CustomerRequest capturedRequest = requestCaptor.getValue();

        assertEquals("Amit Verma", capturedRequest.name());
        assertEquals("amit@example.com", capturedRequest.email());
        assertEquals("ABC Technologies", capturedRequest.company());
        assertEquals("9876543210", capturedRequest.phone());
    }

    @Test
    void shouldThrowExceptionForInvalidJsonPayload() {

        // Arrange
        String invalidPayload = """
            {
                "name": "Rahul",
                "email": "rahul@example.com",
                "company": "ABC"
            """;

        AiAction action = AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                invalidPayload,
                LocalDateTime.now().plusMinutes(15)
        );

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> aiActionExecutor.execute(action)
        );

        // Verify

        /*This is important.
        We're not just checking that an exception occurred.
        We're also checking that the executor didn't attempt to create a customer after receiving invalid JSON.
        That protects an important business rule: invalid action payloads must never reach the customer creation service.*/
        verifyNoInteractions(customerService);
    }


    /*What are we proving?
    If this test passes, we're proving that:
            1. Valid JSON can be deserialized.
            2. Bean Validation detects the invalid customer data.
            3. The executor throws the expected exception.
            4. CustomerService is never called.*/
    @Test
    void shouldRejectCustomerCreationWhenValidationFails() {

        // Arrange
        String invalidPayload = """
            {
                "name": "",
                "email": "rahul@example.com",
                "company": "ABC",
                "phone": "9999999999"
            }
            """;

        AiAction action = AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                invalidPayload,
                LocalDateTime.now().plusMinutes(15)
        );

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> aiActionExecutor.execute(action)
        );

        // Verify
        verifyNoInteractions(customerService);
    }

    @Test
    void shouldRejectCustomerCreationWhenEmailIsInvalid() {

        // Arrange
        String invalidPayload = """
            {
                "name": "Rahul",
                "email": "rahul-invalid-email",
                "company": "ABC",
                "phone": "9999999999"
            }
            """;

        AiAction action = AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                invalidPayload,
                LocalDateTime.now().plusMinutes(15)
        );

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> aiActionExecutor.execute(action)
        );

        // Verify
        verifyNoInteractions(customerService);
    }
}
