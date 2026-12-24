package com.anish.ai_business_assistant.ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    @Bean
    public ChatClient chatClient(
            ChatModel chatModel,                // ChatModel:   Spring AI's abstraction for the underlying language model. In our case, Ollama provides the implementation.
            SessionService sessionService) {       // SessionService:   Responsible for managing conversations, retrieving previous messages and storing new events.

        return ChatClient.builder(chatModel)
                .defaultAdvisors(
                        SessionAdvisors.builder(sessionService)     // SessionAdvisors :    Connects session memory with ChatClient.
                                .compaction(
                                        new TurnCountTrigger(10),       // When a conversation reaches 10 turns, its active context is reduced.
                                        WindowCompactionStrategy.builder()
                                                .lastTurns(5)       //The last 5 turns are retained in the active context.
                                                .build()
                                )
                                .build()
                )
                .build();
    }
}
