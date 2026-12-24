package com.anish.ai_business_assistant.ai.action.controller;

import com.anish.ai_business_assistant.ai.action.entity.AiAction;
import com.anish.ai_business_assistant.ai.action.entity.AiActionType;
import com.anish.ai_business_assistant.ai.action.service.AiActionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/*These tests verify that the controller invokes the correct service method and returns HTTP 200.
They do not verify that an action was actually approved, executed, or rejected.
That business logic was covered separately in AiActionServiceTest*/

@WebMvcTest(AiActionController.class)
class AiActionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiActionService aiActionService;

    private AiAction createAction() {
        return AiAction.create(
                AiActionType.CREATE_CUSTOMER,
                """
                {
                    "name": "Rahul",
                    "email": "rahul@example.com",
                    "company": "ABC",
                    "phone": "9999999999"
                }
                """,
                LocalDateTime.now().plusMinutes(15)
        );
    }

    @Test
    void shouldGetPendingAction() throws Exception {

        AiAction action = createAction();

        when(aiActionService.getPendingAction(1L))
                .thenReturn(action);

        mockMvc.perform(get("/api/ai/actions/1"))
                .andExpect(status().isOk());

        verify(aiActionService, times(1)).getPendingAction(1L);
    }

    @Test
    void shouldApproveAction() throws Exception {

        AiAction action = createAction();

        when(aiActionService.approveAction(1L))
                .thenReturn(action);

        mockMvc.perform(post("/api/ai/actions/1/approve"))
                .andExpect(status().isOk());

        verify(aiActionService, times(1)).approveAction(1L);
    }

    @Test
    void shouldRejectAction() throws Exception {

        AiAction action = createAction();

        when(aiActionService.rejectAction(1L))
                .thenReturn(action);

        mockMvc.perform(post("/api/ai/actions/1/reject"))
                .andExpect(status().isOk());

        verify(aiActionService, times(1)).rejectAction(1L);
    }
}
