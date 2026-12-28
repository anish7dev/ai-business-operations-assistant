# AI Business Operations Assistant

A Java-based AI business operations assistant built with Spring Boot and Spring AI. The application combines conversational AI, persistent conversation memory, customer-management capabilities, and a human-approved workflow for business actions.

The goal is to move beyond a read-only chatbot: the assistant can retrieve customer information and prepare a business action, while execution remains behind an explicit approval step.

> **Project status:** Core customer APIs, AI chat, JDBC-backed conversation memory, customer-search tooling, and the customer-creation approval workflow are implemented. Automated tests cover the main service, repository, API, workflow, scheduler, concurrency, and exception-handling paths. Docker configuration has been added using Docker Compose. Actual container execution, deployment validation, and production hardening remain follow-on work.

## Key capabilities

- **Customer management:** Spring MVC REST endpoints backed by Spring Data JPA and PostgreSQL.
- **AI-powered chat:** Spring AI `ChatClient` connected to a locally hosted Ollama model.
- **Persistent conversation memory:** JDBC-backed Spring AI session storage.
- **Customer search tool:** The AI can use a read-only tool to search customers by full or partial name.
- **Human-in-the-loop actions:** Customer creation is prepared as a pending action. It is not executed merely because the user asks for it.
- **Explicit approval and rejection:** A pending action can be approved and executed or rejected through the action API/tools.
- **Action lifecycle management:** Actions have explicit states and pending actions are subject to expiration.
- **Consistent API errors:** A global exception handler returns a structured `ApiError` response.
- **Automated tests and coverage:** JUnit, Mockito, Spring Boot test support, and JaCoCo.

## Technology stack

| Area | Technology |
|---|---|
| Language | Java 17 |
| Application framework | Spring Boot 4.2.1 |
| AI integration | Spring AI 2.1.1 |
| Local model runtime | Ollama |
| Configured chat model | `qwen2.5:1.5b` |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL |
| Validation | Jakarta Bean Validation / Spring Boot Validation |
| Build | Maven |
| Testing | JUnit, Mockito, Spring Boot Test, MockMvc |
| Coverage | JaCoCo |

## Architecture at a glance

```text
Client
  |
  v
Spring MVC REST API
  |--------------------------|
  v                          v
Customer module            AI chat module
  |                          |
  v                          v
Customer service           AiService / ChatClient
  |                          |
  v                          +----> Ollama model
PostgreSQL                  |
                             +----> Customer search tool
                             |
                             +----> Customer action tools
                                      |
                                      v
                                AI Action service
                                      |
                               Approval required
                                      |
                                      v
                                Action executor
                                      |
                                      v
                                Customer service

PostgreSQL also stores customer/action data and JDBC-backed
Spring AI conversation/session memory.
```

See [Architecture](docs/architecture.md) for component responsibilities and [AI Action Workflow](docs/ai-action-workflow.md) for the approval lifecycle.

## Prerequisites

Install and configure:

1. JDK 17.
2. PostgreSQL.
3. Ollama.
4. Git (to clone and work with the repository).

The application is configured for PostgreSQL at `localhost:5432` and Ollama at `http://localhost:11434` by default.

## Local setup

### 1. Create the database

Create a PostgreSQL database named:

```sql
CREATE DATABASE ai_business_assistant;
```

The default database URL is:

```text
jdbc:postgresql://localhost:5432/ai_business_assistant
```

### 2. Configure environment variables

The application reads database settings from environment variables:

| Variable | Purpose | Default |
|---|---|---|
| `DB_URL` | JDBC connection URL | `jdbc:postgresql://localhost:5432/ai_business_assistant` |
| `DB_USERNAME` | Database username | `postgres` |
| `DB_PASSWORD` | Database password | No default; provide it in the environment |

Example for the current PowerShell session:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/ai_business_assistant"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "<your-local-password>"
```

Do not commit real credentials, tokens, or local `.env` files.

### 3. Install and start the Ollama model

Start Ollama, then pull the configured model:

```powershell
ollama pull qwen2.5:1.5b
```

The application uses:

```text
http://localhost:11434
```

If Ollama is running at another address, override the application property through the relevant Spring configuration or deployment environment.

### 4. Start the application

From the repository root, on Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS/Linux:

```bash
./mvnw spring-boot:run
```

The default HTTP port is `8080`.

## API overview

The following AI routes are confirmed by the implementation:

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/ai/chat` | Submit a message to the AI assistant |
| `GET` | `/api/ai/actions/{id}` | Retrieve an action |
| `POST` | `/api/ai/actions/{id}/approve` | Approve and execute an action |
| `POST` | `/api/ai/actions/{id}/reject` | Reject an action |

### Chat request

```http
POST /api/ai/chat
Content-Type: application/json
```

```json
{
  "conversationId": "conversation-001",
  "message": "Find the customer named Alex"
}
```

Both fields are validated:
- `conversationId` must not be blank and cannot exceed 100 characters.
- `message` must not be blank and cannot exceed 4,000 characters.

The response contains a `response` field with the assistant's text.

Customer CRUD routes are implemented by `CustomerController`. Consult that controller for the exact route and request contract; this README intentionally does not guess those paths.

## Human approval model

Customer creation follows a prepare-then-approve flow:

1. The user asks the assistant to prepare a customer creation.
2. The AI tool validates the proposed customer data and creates a pending action.
3. The assistant returns the action ID and communicates that the customer has **not** yet been created.
4. The user explicitly approves or rejects the pending action.
5. Approval invokes the action service and executor; rejection marks the action as rejected.

A new customer-creation request is not approval of an earlier request. Ambiguous confirmation should not be treated as approval. See [AI Action Workflow](docs/ai-action-workflow.md).

## Running tests

Run the full test suite:

```powershell
.\mvnw.cmd clean verify
```

Or on macOS/Linux:

```bash
./mvnw clean verify
```

The Maven `verify` lifecycle runs tests and generates the JaCoCo report:

```text
target/site/jacoco/index.html
```

See [Testing Strategy](docs/testing-strategy.md) for test categories and what they verify.

## Configuration and production considerations

The current `application.properties` is primarily a local-development configuration.

Before production deployment:

- Replace `spring.jpa.hibernate.ddl-auto=update` with a controlled schema-migration strategy.
- Disable SQL statement logging unless there is a justified operational need.
- Supply secrets through a secret manager or deployment environment, never source control.
- Configure production database and Ollama/model connectivity explicitly.
- Add authentication and authorization, and enforce action ownership. The current approval workflow must not be treated as user-isolated or production-secure until this is implemented.
- Review network exposure, request limits, observability, backups, and failure handling.
- Use separate development and production configuration profiles.

The system prompt is guidance for the model, **not** an authorization or security boundary. Approval must be enforced by backend controls.

## Documentation

- [Architecture](docs/architecture.md)
- [Customer Management](docs/customer-management.md)
- [AI Chat and Memory](docs/ai-chat-and-memory.md)
- [AI Action Workflow](docs/ai-action-workflow.md)
- [Database Design](docs/database-design.md)
- [Testing Strategy](docs/testing-strategy.md)
- [Development Log](docs/development-log.md)

## Docker Setup

The application uses Docker Compose to run three services:

| Service | Purpose | Port |
|---|---|---|
| app | Spring Boot backend | 8080 |
| postgres | PostgreSQL database | 5432 |
| ollama | Local LLM inference | 11434 |

Docker Compose creates an internal network that allows the services to communicate using their service names.

### Prerequisites

- Docker Engine
- Docker Compose v2
- Git

### 1. Clone the repository

```bash
git clone https://github.com/anish7dev/ai-business-operations-assistant.git
cd ai-business-operations-assistant/ai-business-assistant
```

### 2. Configure environment variables

Create the environment file:

**Windows PowerShell:**
```powershell
Copy-Item .env.example .env
```

**Linux/macOS:**
```bash
cp .env.example .env
```

Update `.env` with a secure database password.

Available configuration:

```properties
DB_USERNAME=postgres
DB_PASSWORD=your_secure_password
OLLAMA_MODEL=qwen2.5:1.5b
```

Never commit the actual `.env` file to version control.

### 3. Start PostgreSQL and Ollama

```bash
docker compose up -d postgres ollama
```

Docker Compose starts both infrastructure services.

Check their status:

```bash
docker compose ps
```

### 4. Download the Ollama model

The Ollama Docker image does not automatically download the configured language model.

Download it using:

```bash
docker compose exec ollama ollama pull qwen2.5:1.5b
```

The model is stored in a persistent Docker volume.

### 5. Build and start the application

```bash
docker compose up -d --build app
```

This builds the Spring Boot application image and starts the backend.

Check running services:

```bash
docker compose ps
```

### 6. Access the application

The application is available at:

```text
http://localhost:8080
```

Health endpoint:

```text
GET http://localhost:8080/api/v1/health
```

The PostgreSQL and Ollama services are published on localhost for development access.

### Useful Docker Commands

**View running containers:**
```bash
docker compose ps
```

**View application logs:**
```bash
docker compose logs -f app
```

**View PostgreSQL logs:**
```bash
docker compose logs -f postgres
```

**View Ollama logs:**
```bash
docker compose logs -f ollama
```

**Stop services:**
```bash
docker compose down
```

**Restart services:**
```bash
docker compose restart
```

### Persistent Storage

Docker Compose uses named volumes:

| Volume | Purpose |
|---|---|
| postgres_data | PostgreSQL database files |
| ollama_data | Downloaded Ollama models |

These volumes preserve data when containers are stopped or recreated.

To remove containers and volumes:

```bash
docker compose down -v
```

**Warning:** The `-v` option deletes the persistent database and model volumes. Database data and downloaded models will need to be recreated.

### Troubleshooting

**Application cannot connect to PostgreSQL**

- Verify that PostgreSQL is running.
- Check its health status using `docker compose ps`.
- Verify database credentials in `.env`.

**Application cannot connect to Ollama**

- Verify that the Ollama service is running and healthy.
- Check Ollama logs.
- Ensure the configured language model has been downloaded.

**Missing database password**

Ensure `.env` exists and contains a valid `DB_PASSWORD` value before starting Docker Compose.


## Current scope and next steps

Implemented scope:
- Customer management APIs and persistence.
- AI chat using Spring AI and Ollama.
- JDBC-backed conversation memory.
- Customer search tool.
- Pending customer-creation actions with explicit approval/rejection.
- Action expiration scheduling.
- Structured exception handling and automated tests.

Planned hardening:
- Authentication, authorization, and action ownership.
- Database migrations and production-specific configuration.
- Docker runtime validation and deployment automation.
- Operational monitoring and production readiness review.

## License

No license has been declared yet. Contact the repository owner before reusing or redistributing this project.
