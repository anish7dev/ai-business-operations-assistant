package com.anish.ai_business_assistant.ai.tools;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import com.anish.ai_business_assistant.ai.action.service.AiActionService;
import com.anish.ai_business_assistant.customer.dto.CustomerRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;
import java.util.stream.Collectors;

@Component
public class CustomerActionTools {

    private final AiActionService aiActionService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public CustomerActionTools(
            AiActionService aiActionService,
            ObjectMapper objectMapper,
            Validator validator) {

        this.aiActionService = aiActionService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @Tool(description = """
            Prepare a customer creation request for user approval.
            Use this tool when the user explicitly asks to create a new customer.
            This tool DOES NOT create the customer.
            It only saves a pending action that requires explicit user approval.
            """)
    public String prepareCustomerCreation(
            @ToolParam(description = "Customer's full name") String name,

            @ToolParam(description = "Customer's email address") String email,

            @ToolParam(description = "Customer's company. Use an empty string if unavailable")
            String company,

            @ToolParam(description = "Customer's phone number. Use an empty string if unavailable")
            String phone) {

        CustomerRequest request = new CustomerRequest(
                name,
                email,
                company,
                phone
        );

        Set<ConstraintViolation<CustomerRequest>> violations =
                validator.validate(request);

        if (!violations.isEmpty()) {

            String errors = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining(", "));

            return "Unable to prepare customer creation request: " + errors;
        }

        try {

            String payload = objectMapper.writeValueAsString(request);

            AiAction action = aiActionService.createAction(
                    AiActionType.CREATE_CUSTOMER,
                    payload
            );

            return """
                    Customer creation request prepared successfully.
                    Action ID: %d
                    Status: PENDING
                    Name: %s
                    Email: %s
                    Company: %s
                    Phone: %s

                    IMPORTANT: The customer has NOT been created.
                    Explicit user approval is required through the approval API.
                    """.formatted(
                    action.getId(),
                    name,
                    email,
                    company,
                    phone
            );

        } catch (JacksonException exception) {

            throw new IllegalStateException(
                    "Unable to prepare customer creation request.",
                    exception
            );
        }
    }

    // approveCustomerCreation
    @Tool(description = """
        Approve and execute a previously prepared customer creation request.

        Use this tool ONLY when the user explicitly confirms approval.
        The action ID must belong to a previously prepared request
        in the current conversation.

        Never invoke this tool merely because the user requested
        customer creation.
        """)
    public String approveCustomerCreation(
            @ToolParam(description = "Action ID of the pending customer creation request")
            Long actionId) {

        try {
            AiAction action = aiActionService.approveAction(actionId);

            return "Customer creation completed successfully. Action ID: "
                    + action.getId()
                    + ". Status: " + action.getStatus();

        } catch (RuntimeException exception) {
            return "Unable to execute customer creation: "
                    + exception.getMessage();
        }
    }

    // rejectCustomerCreation
    @Tool(description = """
        Reject a previously prepared customer creation request.

        Use this tool when the user explicitly asks to cancel
        or reject a pending customer creation request.
        """)
    public String rejectCustomerCreation(
            @ToolParam(description = "Action ID of the pending request")
            Long actionId) {

        try {
            AiAction action = aiActionService.rejectAction(actionId);

            return "Customer creation request rejected. Action ID: "
                    + action.getId();

        } catch (RuntimeException exception) {
            return "Unable to reject the request: " + exception.getMessage();
        }
    }
}
