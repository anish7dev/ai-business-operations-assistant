# Customer Management

## 1. Overview

The customer module provides the application's customer data operations. It follows a conventional Spring layered structure:

```text
CustomerController
       |
       v
CustomerService
       |
       v
CustomerRepository
       |
       v
Customer entity / PostgreSQL
```

The module also supplies the customer-search capability used by the AI assistant.

## 2. Components

- `CustomerController`: exposes customer HTTP endpoints.
- `CustomerService`: contains customer business logic.
- `CustomerRepository`: performs database operations through Spring Data JPA.
- `Customer`: JPA entity representing a customer.
- `CustomerRequest`: validated input contract.
- `CustomerResponse`: output contract.
- `CustomerTools`: read-only customer search tool registered with Spring AI.

## 3. Validation

Customer input is represented by `CustomerRequest` and validated using Jakarta Bean Validation. The same request DTO is used by the customer API and the customer-creation preparation tool.

The preparation tool validates the request before serializing it into an action payload. Invalid input is returned as a preparation failure; no customer is created at that stage.

Consult `CustomerRequest.java` for the authoritative field constraints and messages.

## 4. Customer search through AI

`CustomerTools.searchCustomers(name)` calls the customer service's name-search operation.

Behavior:
- Accepts a full or partial customer name.
- Returns matching customer details in a text representation for the model.
- Returns a clear no-results message when no customers match.

This tool is read-only. It does not create, update, or delete customer records.

## 5. Customer creation through the approval workflow

The AI-facing creation tool does not directly persist a customer. It validates the proposed `CustomerRequest`, serializes it, and asks `AiActionService` to create a `CREATE_CUSTOMER` action.

The customer is created only after the action is explicitly approved and the executor invokes the customer service. See [AI Action Workflow](ai-action-workflow.md).

## 6. API contract

Customer HTTP routes are defined by `CustomerController`. Use that class as the source of truth for exact paths, HTTP methods, query parameters, and response codes. Exact customer route paths are intentionally not duplicated here because they have not been independently verified for this documentation revision.

## 7. Tests

Customer-related tests include:
- `CustomerControllerTest`
- `CustomerApiIntegrationTest`
- `CustomerServiceTest`
- `CustomerServiceIntegrationTest`
- `CustomerRepositoryTest`
- `CustomerToolsTest`

The unit tests isolate controller/service/tool behavior where appropriate. Repository and API integration tests exercise real Spring and persistence behavior according to their test configuration.
