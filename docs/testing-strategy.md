# Testing Strategy

## 1. Goals

The test suite is intended to validate behavior at multiple layers rather than relying on a single end-to-end test category.

It covers:
- Business rules in isolated unit tests.
- Repository behavior against a test persistence environment.
- Service workflows and transaction behavior.
- HTTP request/response and validation behavior.
- Scheduler behavior.
- Concurrent action approval.
- AI orchestration and tool behavior without requiring a live model for every test.

## 2. Test categories

### Unit tests

Unit tests isolate a class and mock its collaborators where appropriate.

Examples:
- `CustomerServiceTest`
- `CustomerControllerTest`
- `AiActionServiceTest`
- `AiActionExecutorTest`
- `AiServiceTest`
- `AiControllerTest`
- `CustomerToolsTest`
- `CustomerActionToolsTest`
- `GlobalExceptionHandlerTest`
- `HealthControllerTest`

A passing mocked unit test demonstrates the behavior of the class under the configured test inputs and collaborator responses. It does not prove that the real database, Ollama model, or external infrastructure behaves identically.

### Repository tests

Examples:
- `CustomerRepositoryTest`
- `AiActionRepositoryTest`

These test persistence queries and repository behavior using the test database configuration.

### Service and workflow integration tests

Examples:
- `CustomerServiceIntegrationTest`
- `AiActionServiceIntegrationTest`
- `AiActionWorkflowIntegrationTest`

These exercise multiple application components together and validate persistence/business workflow behavior.

### HTTP/API integration tests

Examples:
- `CustomerApiIntegrationTest`
- `AiActionApiIntegrationTest`
- `AiControllerApiIntegrationTest`

These use Spring's HTTP testing infrastructure to exercise routing, JSON conversion, validation, controller behavior, and response contracts.

The AI chat API integration test mocks `AiService`; it tests the HTTP layer without making a real Ollama inference request.

### Scheduler and concurrency tests

Examples:
- `AiActionSchedulerIntegrationTest`
- `AiActionConcurrencyIntegrationTest`

These target pending-action expiration and protection against concurrent action execution.

## 3. Important behavior covered

- Customer CRUD/service rules and repository queries.
- Customer API validation and HTTP responses.
- Customer search tool behavior.
- Customer creation preparation and validation.
- Action approval, rejection, execution, and persisted status.
- Action retrieval through HTTP.
- Action expiration scheduling.
- Concurrent approval behavior.
- AI service request orchestration and failure propagation.
- Chat API request validation.
- Global exception response mapping.

## 4. Run the suite

Windows PowerShell:

```powershell
.\mvnw.cmd clean verify
```

macOS/Linux:

```bash
./mvnw clean verify
```

Run a single test class:

```powershell
.\mvnw.cmd -Dtest=GlobalExceptionHandlerTest test
```

For multiple class names in PowerShell, quote the selector:

```powershell
.\mvnw.cmd "-Dtest=CustomerToolsTest,CustomerActionToolsTest" test
```

## 5. JaCoCo report

The Maven build includes JaCoCo 0.8.13. The report is generated during the `verify` phase:

```text
target/site/jacoco/index.html
```

Coverage is a diagnostic tool. Prioritize uncovered business rules, failure paths, state transitions, and meaningful branches. Do not add tests solely to increase line coverage for trivial accessors or boilerplate.

## 6. Interpreting test results

- **Unit test passes:** the isolated unit behaves as asserted with the mocked dependencies.
- **Repository test passes:** the tested repository behavior works against the test persistence configuration.
- **Integration test passes:** the exercised application components work together under the test configuration.
- **API integration test passes:** the tested HTTP path, validation, serialization, and response behavior work under the test configuration.
- **Concurrency test passes:** the tested concurrent scenario is handled as asserted; it does not prove correctness under every possible production load or database topology.

A green test suite is important evidence, not a guarantee that the system is production-ready. Authentication, authorization, deployment, operational monitoring, and real model/infrastructure behavior need their own validation.
