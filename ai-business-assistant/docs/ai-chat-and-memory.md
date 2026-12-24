# AI Chat and Conversation Memory

## 1. Overview

The AI chat feature uses Spring AI's `ChatClient` and an Ollama-hosted model. The HTTP entry point is `POST /api/ai/chat`.

The configured model is `qwen2.5:1.5b`, served by Ollama at `http://localhost:11434` by default.

## 2. Request flow

```text
POST /api/ai/chat
       |
       v
AiController
       |
       v
AiService.generateResponse(conversationId, message)
       |
       v
ChatClient prompt
  |       |          |
  |       |          +--> Session advisor using conversationId
  |       +-------------> CustomerTools
  +---------------------> CustomerActionTools
       |
       v
Ollama model
       |
       v
ChatResponse
```

`AiController` accepts a validated `ChatRequest` and returns a `ChatResponse`.

## 3. Chat request validation

`ChatRequest` currently applies these constraints:

| Field | Constraint |
|---|---|
| `conversationId` | Must not be blank; maximum 100 characters |
| `message` | Must not be blank; maximum 4,000 characters |

Invalid requests are rejected by Spring MVC validation before the AI service is invoked. The API integration tests verify these HTTP validation paths.

Example:

```http
POST /api/ai/chat
Content-Type: application/json
```

```json
{
  "conversationId": "conversation-001",
  "message": "Search for a customer named Alex"
}
```

The response DTO contains the assistant response as a `response` field.

## 4. Tools available to the model

### Customer search

`CustomerTools` exposes a read-only search operation. It looks up customers by full or partial name through `CustomerService`.

### Customer action tools

`CustomerActionTools` exposes preparation, approval, and rejection operations. Customer creation is prepared as a pending action and requires explicit approval before execution.

Tool descriptions and the system prompt communicate the intended conversational rules. The backend action service remains responsible for validating and executing state transitions.

## 5. Conversation memory

The application includes Spring AI JDBC session support:

```properties
spring.ai.session.repository.jdbc.initialize-schema=always
```

The AI service associates requests with the supplied `conversationId` using Spring AI's session advisor. The JDBC-backed repository is intended to persist conversation/session state in the relational database, allowing the application to retain session context beyond a single request and application restart.

The Spring AI session tables are managed by the session JDBC integration. They are separate from the application's customer and AI action domain entities.

## 6. Conversational approval rules

The system prompt instructs the model to:
- Communicate the action ID after preparing a customer creation.
- Ask for explicit approval before execution.
- Use the action ID returned by the preparation tool; never invent one.
- Treat explicit rejection/cancellation as a rejection request.
- Never treat a new creation request as approval of an earlier action.
- Ask for clarification when multiple pending actions make a confirmation ambiguous.
- Report success only when the approval tool confirms execution.

These are model-behavior instructions, not a substitute for backend authorization. The application must enforce identity, ownership, and permissions in backend code before production use.

## 7. Configuration

```properties
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.chat.model=qwen2.5:1.5b
spring.ai.session.repository.jdbc.initialize-schema=always
```

## 8. Tests

AI tests include:
- `AiServiceTest`
- `AiControllerTest`
- `AiControllerApiIntegrationTest`
- `CustomerToolsTest`
- `CustomerActionToolsTest`

The chat API integration tests use a mocked AI service. They exercise the Spring MVC request/validation/response path without making a real Ollama inference call. The service unit tests verify the ChatClient orchestration with mocked collaborators.
