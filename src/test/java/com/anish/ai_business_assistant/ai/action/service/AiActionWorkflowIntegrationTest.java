package com.anish.ai_business_assistant.ai.action.service;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionStatus;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import com.anish.ai_business_assistant.ai.action.executor.AiActionExecutor;
import com.anish.ai_business_assistant.ai.action.repository.AiActionRepository;
import com.anish.ai_business_assistant.customer.entity.Customer;
import com.anish.ai_business_assistant.customer.repository.CustomerRepository;
import com.anish.ai_business_assistant.customer.service.CustomerService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        AiActionService.class,
        AiActionExecutor.class,
        CustomerService.class,
        AiActionWorkflowIntegrationTest.TestConfig.class
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AiActionWorkflowIntegrationTest {

    @Autowired
    private AiActionService aiActionService;

    @Autowired
    private AiActionRepository aiActionRepository;

    @Autowired
    private CustomerRepository customerRepository;


    /*
    Test 1: Successful approval
    Expected flow:
    1. Create an action with customer details.
    2. Save it in PostgreSQL as PENDING.
    3. Approve the action.
    4. Executor converts JSON into CustomerRequest.
    5. Validator checks the request.
    6. CustomerService creates the customer.
    7. CustomerRepository persists the customer.
    8. Action status becomes EXECUTED.
    We then query PostgreSQL to verify both records.
    */
    @Test
    void shouldCreateCustomerWhenActionIsApproved() {

        String email = "workflow-" + UUID.randomUUID() + "@example.com";

        String payload = """
                {
                    "name": "Rahul",
                    "email": "%s",
                    "company": "ABC",
                    "phone": "9999999999"
                }
                """.formatted(email);

        // Arrange: Create a pending action.
        AiAction action = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                payload
        );

        assertEquals(AiActionStatus.PENDING, action.getStatus());

        // Act: Approve the action.
        AiAction result = aiActionService.approveAction(action.getId());

        // Assert: Action should be executed.
        assertEquals(AiActionStatus.EXECUTED, result.getStatus());
        assertNotNull(result.getExecutedAt());

        // Assert: Customer should actually exist in PostgreSQL.
        Customer customer = customerRepository.findByEmail(email)
                .orElseThrow();

        assertEquals("Rahul", customer.getName());
        assertEquals("ABC", customer.getCompany());
    }

    /*
    Test 2: Invalid customer payload
    Expected flow:
    1. Create an action with an empty customer name.
    2. Approve the action.
    3. Executor validation fails.
    4. Customer creation never happens.
    5. Action transaction rolls back.
    6. Action remains PENDING.
    This verifies that invalid AI-generated data cannot silently become a customer record.
        */
    @Test
    void shouldNotCreateCustomerWhenActionPayloadIsInvalid() {

        String email = "invalid-" + UUID.randomUUID() + "@example.com";

        String payload = """
                {
                    "name": "",
                    "email": "%s",
                    "company": "ABC",
                    "phone": "9999999999"
                }
                """.formatted(email);

        // Arrange: Save an action with invalid customer data.
        AiAction action = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                payload
        );

        // Act + Assert: Approval should fail validation.
        assertThrows(
                IllegalArgumentException.class,
                () -> aiActionService.approveAction(action.getId())
        );

        // Assert: No customer should have been inserted.
        assertFalse(customerRepository.existsByEmail(email));

        // Assert: Action transaction should have rolled back.
        AiAction savedAction = aiActionRepository.findById(action.getId())
                .orElseThrow();

        assertEquals(AiActionStatus.PENDING, savedAction.getStatus());
    }

    /*
    Why are we creating ObjectMapper and Validator beans?

    Our executor requires these two dependencies:
    ObjectMapper
    - Converts the JSON action payload into a CustomerRequest object.
    Validator
    - Checks whether the deserialized customer request satisfies Bean Validation rules.
    We're providing real instances, not mocks.

    This lets the executor perform actual JSON deserialization and validation.
    */
    @TestConfiguration
    static class TestConfig {

        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper();
        }

        @Bean
        Validator validator() {
            return Validation.buildDefaultValidatorFactory()
                    .getValidator();
        }
    }
}