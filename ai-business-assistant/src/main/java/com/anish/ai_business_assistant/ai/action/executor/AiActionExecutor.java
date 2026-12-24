package com.anish.ai_business_assistant.ai.action.executor;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.customer.dto.CustomerRequest;
import com.anish.ai_business_assistant.customer.service.CustomerService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AiActionExecutor {

    private final CustomerService customerService;
    private final ObjectMapper objectMapper;

    /*Why are we using Validator separately?
    Your CustomerRequest has annotations such as:
            - @NotBlank
            - @Email
            - @Pattern
            - @Size
    However, Jackson's ObjectMapper only converts JSON into a Java object. It does not automatically execute Bean Validation.
    Therefore, we explicitly call:
        validator.validate(request);
    This ensures that AI-generated data follows the same validation rules as your REST API. */

    private final Validator validator;

    public AiActionExecutor(
            CustomerService customerService,
            ObjectMapper objectMapper,
            Validator validator) {

        this.customerService = customerService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    public void execute(AiAction action) {

        switch (action.getActionType()) {

            case CREATE_CUSTOMER -> createCustomer(action);

            default -> throw new IllegalArgumentException(
                    "Unsupported action type: " + action.getActionType()
            );
        }
    }

    private void createCustomer(AiAction action) {

        try {
            CustomerRequest request = objectMapper.readValue(
                    action.getPayload(),
                    CustomerRequest.class
            );

            Set<ConstraintViolation<CustomerRequest>> violations =
                    validator.validate(request);

            if (!violations.isEmpty()) {

                String errors = violations.stream()
                        .map(ConstraintViolation::getMessage)
                        .collect(Collectors.joining(", "));

                throw new IllegalArgumentException(
                        "Customer validation failed: " + errors
                );
            }

            customerService.createCustomer(request);

        } catch (JacksonException exception) {

            throw new IllegalArgumentException(
                    "Invalid customer action payload.",
                    exception
            );
        }
    }
}
