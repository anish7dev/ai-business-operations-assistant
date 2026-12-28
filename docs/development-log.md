# Development Log

This file records the implemented project milestones. Update it when a feature or phase is actually completed; do not use it as a list of unverified intentions.

## Project foundation

- Created the Spring Boot application using Java 17.
- Configured Maven and Spring AI dependency management.
- Added PostgreSQL and Spring Data JPA persistence.
- Added environment-variable based datasource configuration.

## Customer management

- Added customer entity, repository, service, request/response DTOs, and REST controller.
- Added request validation and customer search behavior.
- Added customer service, repository, controller, and API tests.

## AI chat and memory

- Integrated Spring AI `ChatClient` with Ollama.
- Configured the `qwen2.5:1.5b` chat model.
- Added chat request/response DTOs and `/api/ai/chat`.
- Added JDBC-backed Spring AI session persistence and conversation ID association.
- Added customer-search tooling for the AI assistant.
- Added AI service, controller, and tool tests.

## Human-approved AI actions

- Added the AI action entity, type, status, repository, service, executor, controller, and response DTO.
- Added customer-creation preparation that stores a pending action rather than creating the customer immediately.
- Added explicit approval and rejection operations.
- Added transactional execution and pessimistic locking for approval.
- Added pending-action expiration scheduling.
- Added workflow, service, controller/API, scheduler, executor, and concurrency tests.

## Reliability and error handling

- Added centralized exception handling and a shared API error response.
- Added tests for not-found, conflict, database-integrity, and request-validation exception mappings.
- Added chat API validation integration tests.
- Configured JaCoCo coverage reporting in Maven.

## Current project state

The core backend functionality and the major automated test categories are implemented. Documentation is being established alongside the codebase.

## Follow-on work

These items are not represented as completed features:

- Authentication, authorization, and action ownership.
- Production-specific configuration and secret management review.
- Versioned database migrations.
- Dockerization and deployment.
- Production observability and operational readiness.
