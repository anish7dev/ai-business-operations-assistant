# Database Design

## 1. Overview

PostgreSQL is the relational persistence layer. The application uses Spring Data JPA/Hibernate for its domain entities and Spring AI JDBC session support for conversation/session persistence.

The principal application domain entities are:

- `Customer`
- `AiAction`

Spring AI session JDBC tables are managed by the Spring AI integration and are separate from the application's domain model.

## 2. Customer data

The `Customer` entity represents customer records managed by the customer module.

Related classes:
- `Customer`
- `CustomerRepository`
- `CustomerService`
- `CustomerRequest`
- `CustomerResponse`

The repository encapsulates database access; business rules are handled by the service. Customer request validation is defined in the DTO.

Refer to the entity source for the authoritative column names, types, nullability, and constraints. This document avoids duplicating schema details that may change with the entity.

## 3. AI action data

The `AiAction` entity stores a prepared business operation and its lifecycle state.

Related types:
- `AiAction`
- `AiActionType`
- `AiActionStatus`
- `AiActionRepository`
- `AiActionService`

The currently supported action type is `CREATE_CUSTOMER`. The action lifecycle includes `PENDING`, `APPROVED`, `EXECUTED`, `REJECTED`, and `EXPIRED`.

The action payload contains the serialized customer request used by the executor when an action is approved. The action repository includes a pessimistic-locking query used by the approval workflow.

## 4. Conversation/session persistence

The application includes the Spring AI JDBC session starter and configures:

```properties
spring.ai.session.repository.jdbc.initialize-schema=always
```

This enables the JDBC-backed session repository to initialize its required schema. Conversation/session records are managed by the Spring AI integration rather than by the application's `Customer` or `AiAction` entities.

## 5. Database configuration

Current defaults:

```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/ai_business_assistant}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
```

`DB_URL` and `DB_USERNAME` have local defaults. `DB_PASSWORD` must be supplied through the environment.

## 6. Schema lifecycle

The current development configuration uses Hibernate `ddl-auto=update`. This is convenient during development, but it is not a substitute for versioned database migrations in production.

Before production:
- Introduce a migration tool such as Flyway or Liquibase.
- Review and version schema changes.
- Back up data before applying migrations.
- Avoid relying on automatic schema mutation at application startup.
- Review the Spring AI session schema initialization behavior for the target environment.

## 7. Transaction and concurrency considerations

The action approval path uses transaction management and pessimistic locking to coordinate concurrent approvals. This is important because two requests must not both execute the same pending action.

The integration test `AiActionConcurrencyIntegrationTest` verifies the concurrency behavior against the configured test persistence environment.

## 8. Suggested future schema hardening

- Add action ownership/tenant references when authentication and authorization are introduced.
- Add indexes based on actual query plans and access patterns.
- Define retention policies for old action and conversation records.
- Ensure sensitive customer data is not unnecessarily copied into logs or AI prompts.
