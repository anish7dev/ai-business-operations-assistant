# Architecture

## 1. Overview

The application is a modular Spring Boot backend. It exposes REST APIs for customer operations and AI conversations. The AI layer uses Spring AI's `ChatClient` to communicate with an Ollama-hosted model and makes selected application capabilities available as tools.

The application separates AI interpretation from business execution. The AI can search for customer information and prepare a customer-creation action, but the action service controls its lifecycle and execution.

## 2. High-level component view

```text
HTTP client
    |
    v
Spring MVC controllers
    |-----------------------------|
    v                             v
CustomerController              AiController
    |                             |
    v                             v
CustomerService                 AiService
    |                             |
    v                             v
CustomerRepository              Spring AI ChatClient
    |                             |
    v                             +---- Ollama
PostgreSQL                       |
                                 +---- CustomerTools
                                 |
                                 +---- CustomerActionTools
                                           |
                                           v
                                     AiActionService
                                           |
                                  AiActionRepository
                                           |
                                      PostgreSQL
                                           |
                                     AiActionExecutor
                                           |
                                      CustomerService
```

The JDBC-backed Spring AI session repository also persists conversation/session memory in the configured relational database.

## 3. Package responsibilities

| Package | Responsibility |
|---|---|
| `customer.controller` | HTTP endpoints for customer operations |
| `customer.service` | Customer business logic |
| `customer.repository` | Customer persistence and queries |
| `customer.entity` | Customer JPA entity |
| `customer.dto` | Customer request/response contracts |
| `ai.controller` | AI chat HTTP endpoint |
| `ai.service` | Builds and executes Spring AI chat requests |
| `ai.config` | AI-related configuration |
| `ai.tools` | Functions exposed to the AI model |
| `ai.dto` | Chat request/response contracts |
| `ai.action.controller` | Action retrieval, approval, and rejection endpoints |
| `ai.action.service` | Action lifecycle and transactional orchestration |
| `ai.action.executor` | Executes supported business actions |
| `ai.action.repository` | Action persistence and locking queries |
| `ai.action.scheduler` | Expires eligible pending actions |
| `ai.action.entity` | Action entity, type, and status |
| `ai.action.dto` | Action response contract |
| `common.exception` | Centralized exception-to-HTTP mapping |
| `common.dto` | Shared API error response |
| `health.web` | Health endpoint and response |

## 4. Request flows

### Customer API flow

```text
HTTP request
  -> CustomerController
  -> CustomerService
  -> CustomerRepository
  -> PostgreSQL
  -> response DTO
```

The controller handles HTTP concerns, the service contains business rules, and the repository handles persistence.

### AI chat flow

```text
POST /api/ai/chat
  -> AiController
  -> AiService
  -> ChatClient
  -> Ollama model
       |-> CustomerTools (read/search)
       |-> CustomerActionTools (prepare/approve/reject)
  -> assistant response
```

`AiService` supplies conversational approval instructions, registers the tools, and associates the request with the supplied conversation ID through Spring AI session advising.

### Approved action flow

```text
Explicit user approval
  -> action approval endpoint/tool
  -> AiActionService
  -> lock and validate action state
  -> AiActionExecutor
  -> CustomerService
  -> database transaction commits
```

The action workflow is described in detail in [ai-action-workflow.md](ai-action-workflow.md).

## 5. Persistence and transaction boundaries

PostgreSQL stores application business data. Spring Data JPA repositories are used for customer and AI action persistence. Spring AI session JDBC support provides relational persistence for conversation/session memory.

The action service uses transaction management and a pessimistic-locking repository query when approving an action. This is intended to prevent concurrent requests from executing the same pending action more than once. The concurrency integration test exercises this behavior.

## 6. Error handling

`GlobalExceptionHandler` maps supported exceptions into a shared `ApiError` response:
- `NoSuchElementException` -> HTTP 404.
- `IllegalArgumentException` -> HTTP 409 in the current implementation.
- `DataIntegrityViolationException` -> HTTP 409 with a generic database-constraint message.
- `MethodArgumentNotValidException` -> HTTP 400 with field-level validation messages.

The exact response structure is defined by `common.dto.ApiError`.

## 7. Design principles

- Keep HTTP controllers separate from business services.
- Keep persistence behind repositories.
- Expose narrowly scoped capabilities to the AI through tools.
- Keep business execution in backend services, not in model-generated text.
- Require explicit approval for customer-creation execution.
- Use transactions and locking around state-changing action execution.
- Test business rules and HTTP contracts at appropriate layers.

## 8. Known limitations and hardening

- Authentication and authorization/action ownership are not yet implemented as a production security boundary.
- A prompt instruction alone cannot authorize an operation.
- Local configuration uses Hibernate schema auto-update and SQL logging; production requires controlled migrations and safer logging.
- Production deployment, containerization, and operational monitoring remain follow-on work.
