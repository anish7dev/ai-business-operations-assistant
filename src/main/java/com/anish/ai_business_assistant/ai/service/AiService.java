package com.anish.ai_business_assistant.ai.service;

import com.anish.ai_business_assistant.ai.tools.CustomerActionTools;
import com.anish.ai_business_assistant.ai.tools.CustomerTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.stereotype.Service;

@Service
public class AiService {

    private final ChatClient chatClient;
    private final CustomerTools customerTools;
    private final CustomerActionTools customerActionTools;

    // Inject the ChatClient configured in AiConfig
    public AiService(ChatClient chatClient,CustomerTools customerTools,CustomerActionTools customerActionTools) {
        this.chatClient = chatClient;
        this.customerTools = customerTools;
        this.customerActionTools = customerActionTools;
    }

    /*
        | Step | Operation | Purpose |
        |---|---|---|
        | 1 | `chatClient.prompt()` | Starts a new AI prompt |
        | 2 | `.system(...)` | Supplies the AI's system instructions |
        | 3 | `.user(message)` | Passes the user's message |
        | 4 | `.tools(...)` | Makes customer-related tools available |
        | 5 | `.advisors(SessionAdvisors.session(conversationId))` | Associates the conversation with its session |
        | 6 | `.call().content()` | Executes the AI interaction and retrieves its response |
    */
    public String generateResponse(String conversationId,String message) {

        return chatClient.prompt()
                .system("""
                        CONVERSATIONAL APPROVAL RULES:                                                
                        1. When a customer creation request is prepared, communicate
                           its Action ID and ask the user for explicit approval.                                               
                        2. If the user explicitly confirms the pending request,
                           invoke approveCustomerCreation using the correct Action ID.                                                
                        3. If the user explicitly rejects or cancels the request,
                           invoke rejectCustomerCreation.                                                
                        4. Never interpret a new customer creation request as approval
                           of an earlier pending request.                                                
                        5. Never assume approval from ambiguous responses.                                                
                        6. Use the Action ID returned by the preparation tool.
                           Never invent an Action ID.                                                
                        7. Only report successful execution when the approval tool
                           confirms successful execution.                                                
                        8. If multiple pending actions exist and the user's confirmation
                           does not clearly identify which one they mean, ask for clarification.
                        """)
                .user(message)
                .tools(customerTools,customerActionTools)
                .advisors(SessionAdvisors.session(conversationId))
                .call()
                .content();
    }
}