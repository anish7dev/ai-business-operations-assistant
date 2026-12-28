package com.anish.ai_business_assistant.ai.controller;

import com.anish.ai_business_assistant.ai.dto.ChatRequest;
import com.anish.ai_business_assistant.ai.dto.ChatResponse;
import com.anish.ai_business_assistant.ai.service.AiService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/*
Understand what these tests prove:

Test	                    What it verifies
Successful chat	            Controller passes the correct request fields to AiService and returns ChatResponse.
Service exception	        Controller allows the exception to propagate to the global exception handler.

*/

@ExtendWith(MockitoExtension.class)
class AiControllerTest {

    @Mock
    private AiService aiService;

    @InjectMocks
    private AiController aiController;

    @Test
    void chat_shouldReturnChatResponse_whenRequestIsValid() {

        // Arrange
        ChatRequest request = new ChatRequest(
                "conversation-123",
                "Find customer John"
        );

        String expectedResponse = "Customer John found.";

        when(aiService.generateResponse(
                "conversation-123",
                "Find customer John"
        )).thenReturn(expectedResponse);

        // Act
        ChatResponse response = aiController.chat(request);

        // Assert
        assertEquals(expectedResponse, response.response());

        verify(aiService).generateResponse(
                "conversation-123",
                "Find customer John"
        );
    }

    @Test
    void chat_shouldPropagateException_whenAiServiceFails() {

        // Arrange
        ChatRequest request = new ChatRequest(
                "conversation-123",
                "Hello"
        );

        when(aiService.generateResponse(
                "conversation-123",
                "Hello"
        )).thenThrow(new RuntimeException("AI service unavailable"));

        // Act & Assert
        RuntimeException exception = org.junit.jupiter.api.Assertions.assertThrows(
                RuntimeException.class,
                () -> aiController.chat(request)
        );

        assertEquals("AI service unavailable", exception.getMessage());
    }
}