package com.anish.ai_business_assistant.ai.action.controller;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionStatus;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import com.anish.ai_business_assistant.ai.action.repository.AiActionRepository;
import com.anish.ai_business_assistant.ai.action.service.AiActionService;
import com.anish.ai_business_assistant.customer.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


/*
What these tests prove?

Approve action	HTTP request triggers the real executor and creates a customer in PostgreSQL.
Reject action	HTTP request changes the action status to REJECTED without creating a customer.
Fetch action	HTTP GET returns the correct pending action and its details.

*/

@SpringBootTest
@AutoConfigureMockMvc
class AiActionApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AiActionService aiActionService;

    @Autowired
    private AiActionRepository aiActionRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @BeforeEach
    void cleanDatabase() {
        aiActionRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void shouldApproveActionAndCreateCustomerThroughHttp() throws Exception {

        AiAction action = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                """
                {
                    "name": "Rahul Sharma",
                    "email": "rahul@example.com",
                    "company": "ABC Technologies",
                    "phone": "9999999999"
                }
                """
        );

        mockMvc.perform(post("/api/ai/actions/" + action.getId() + "/approve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXECUTED"));

        assertEquals(
                AiActionStatus.EXECUTED,
                aiActionRepository.findById(action.getId())
                        .orElseThrow()
                        .getStatus()
        );

        assertTrue(customerRepository.existsByEmail("rahul@example.com"));
    }

    @Test
    void shouldRejectActionThroughHttp() throws Exception {

        AiAction action = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                """
                {
                    "name": "Amit Sharma",
                    "email": "amit@example.com",
                    "company": "XYZ Technologies",
                    "phone": "8888888888"
                }
                """
        );

        mockMvc.perform(post("/api/ai/actions/" + action.getId() + "/reject"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        assertEquals(
                AiActionStatus.REJECTED,
                aiActionRepository.findById(action.getId())
                        .orElseThrow()
                        .getStatus()
        );

        assertFalse(customerRepository.existsByEmail("amit@example.com"));
    }

    @Test
    void shouldFetchPendingActionThroughHttp() throws Exception {

        AiAction action = aiActionService.createAction(
                AiActionType.CREATE_CUSTOMER,
                """
                {
                    "name": "Vikas Kumar",
                    "email": "vikas@example.com",
                    "company": "Tech Solutions",
                    "phone": "7777777777"
                }
                """
        );

        mockMvc.perform(get("/api/ai/actions/" + action.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(action.getId()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.actionType").value("CREATE_CUSTOMER"));
    }
}