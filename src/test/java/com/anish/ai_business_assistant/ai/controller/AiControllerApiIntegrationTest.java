package com.anish.ai_business_assistant.ai.controller;

import com.anish.ai_business_assistant.ai.service.AiService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AiControllerApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiService aiService;

    @Test
    void shouldReturnAiResponseThroughHttp() throws Exception {

        when(aiService.generateResponse(
                "conversation-123",
                "Hello"
        )).thenReturn("Hello! How can I help you?");

        mockMvc.perform(post("/api/ai/chat")
                        .contentType("application/json")
                        .content("""
                                {
                                    "conversationId": "conversation-123",
                                    "message": "Hello"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response")
                        .value("Hello! How can I help you?"));

        verify(aiService).generateResponse(
                "conversation-123",
                "Hello"
        );
    }

    @Test
    void shouldReturnBadRequest_whenConversationIdIsBlank() throws Exception {

        mockMvc.perform(post("/api/ai/chat")
                        .contentType("application/json")
                        .content("""
                                {
                                    "conversationId": " ",
                                    "message": "Hello"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiService);
    }

    @Test
    void shouldReturnBadRequest_whenConversationIdExceeds100Characters() throws Exception {

        String conversationId = "a".repeat(101);

        mockMvc.perform(post("/api/ai/chat")
                        .contentType("application/json")
                        .content("""
                                {
                                    "conversationId": "%s",
                                    "message": "Hello"
                                }
                                """.formatted(conversationId)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiService);
    }

    @Test
    void shouldReturnBadRequest_whenMessageIsBlank() throws Exception {

        mockMvc.perform(post("/api/ai/chat")
                        .contentType("application/json")
                        .content("""
                                {
                                    "conversationId": "conversation-123",
                                    "message": " "
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiService);
    }

    @Test
    void shouldReturnBadRequest_whenMessageExceeds4000Characters() throws Exception {

        String message = "a".repeat(4001);

        mockMvc.perform(post("/api/ai/chat")
                        .contentType("application/json")
                        .content("""
                                {
                                    "conversationId": "conversation-123",
                                    "message": "%s"
                                }
                                """.formatted(message)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiService);
    }
}