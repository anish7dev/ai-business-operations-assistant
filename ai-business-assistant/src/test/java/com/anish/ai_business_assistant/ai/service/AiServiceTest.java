package com.anish.ai_business_assistant.ai.service;

import com.anish.ai_business_assistant.ai.tools.CustomerActionTools;
import com.anish.ai_business_assistant.ai.tools.CustomerTools;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiServiceTest {

    @Mock
    private ChatClient chatClient;

    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec responseSpec;

    @Mock
    private CustomerTools customerTools;

    @Mock
    private CustomerActionTools customerActionTools;

    private AiService aiService;

    @BeforeEach
    void setUp() {
        aiService = new AiService(
                chatClient,
                customerTools,
                customerActionTools
        );
    }

    @Test
    void generateResponse_shouldReturnAiResponse_whenRequestIsSuccessful() {

        // Arrange
        String conversationId = "conversation-123";
        String message = "Find customer John";
        String expectedResponse = "I found the customer John.";

        when(chatClient.prompt()).thenReturn(requestSpec);

        when(requestSpec.system(any(String.class)))
                .thenReturn(requestSpec);

        when(requestSpec.user(message))
                .thenReturn(requestSpec);

        when(requestSpec.tools(customerTools, customerActionTools))
                .thenReturn(requestSpec);

        doReturn(requestSpec)
                .when(requestSpec)
                .advisors(any(java.util.function.Consumer.class));

        when(requestSpec.call()).thenReturn(responseSpec);

        when(responseSpec.content()).thenReturn(expectedResponse);

        // Act
        String actualResponse = aiService.generateResponse(
                conversationId,
                message
        );

        // Assert
        assertEquals(expectedResponse, actualResponse);

        verify(chatClient).prompt();
        verify(requestSpec).user(message);
        verify(requestSpec).tools(customerTools, customerActionTools);
        verify(requestSpec).call();
        verify(responseSpec).content();
    }

    @Test
    void generateResponse_shouldPropagateException_whenAiRequestFails() {

        // Arrange
        when(chatClient.prompt())
                .thenThrow(new RuntimeException("AI service unavailable"));

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> aiService.generateResponse(
                        "conversation-123",
                        "Hello"
                )
        );

        assertEquals("AI service unavailable", exception.getMessage());
    }
}