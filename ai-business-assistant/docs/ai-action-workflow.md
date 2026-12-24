# AI Action Workflow

## 1. Purpose

The AI action module provides a controlled path from an AI-proposed business operation to an executed operation.

The key rule is:

> Preparing an action is not the same as executing it. Customer creation requires explicit approval.

This prevents a model response or an initial user request from directly causing a state-changing customer operation.

## 2. Supported action and states

The current action type is:

- `CREATE_CUSTOMER`

The action status enum contains:

- `PENDING`
- `APPROVED`
- `EXECUTED`
- `REJECTED`
- `EXPIRED`

The action entity stores the action data and lifecycle state. See `AiAction.java`, `AiActionType.java`, and `AiActionStatus.java` for the authoritative persisted fields and enum definitions.

## 3. Lifecycle

```text
User asks to create a customer
            |
            v
AI invokes prepareCustomerCreation
            |
            v
Validate CustomerRequest
            |
            v
Serialize request payload
            |
            v
Create AiAction (PENDING)
            |
            v
Return action ID to the user
            |
      User decides
        /      \
       /        \
  Approve      Reject
     |            |
     v            v
approveAction  rejectAction
     |            |
     v            v
Validate state  Mark REJECTED
     |
     v
Execute supported action
     |
     v
CustomerService creates customer
     |
     v
Mark action EXECUTED
```

A pending action can also become `EXPIRED` through the scheduler's expiration process.

## 4. Preparation

`CustomerActionTools.prepareCustomerCreation(...)`:

1. Builds a `CustomerRequest`.
2. Validates it with Jakarta `Validator`.
3. Returns validation messages if the request is invalid.
4. Serializes a valid request to JSON.
5. Calls `AiActionService.createAction(...)` with `CREATE_CUSTOMER`.
6. Returns the action ID and `PENDING` status.
7. Explicitly tells the caller that the customer has not yet been created.

Serialization failures are wrapped in an `IllegalStateException`.

## 5. Approval and execution

The approval path is handled by `AiActionService` and `AiActionExecutor`, not by the language model itself.

The service checks the action and its state, then executes the supported action. The executor validates/deserializes the stored payload and delegates customer creation to `CustomerService`.

The service uses transaction management and a pessimistic-locking repository query for the approval path. This protects the action from concurrent approval attempts. The integration test `AiActionConcurrencyIntegrationTest` exercises the concurrent execution behavior.

The action workflow integration tests also verify that approval creates a customer and rejection does not.

## 6. Rejection

Rejecting an action transitions it to `REJECTED`. It does not create the customer.

The AI-facing rejection tool returns a success or failure message based on the service result.

## 7. Expiration

`AiActionScheduler` periodically invokes the expiration operation. The configured interval is:

```properties
ai.actions.expiration.interval=60000
```

The current configuration therefore schedules the expiration check every 60,000 milliseconds (60 seconds). The scheduler and its integration test cover this behavior.

The exact eligibility window and bulk-update condition should be checked in `AiActionService`/repository when changing expiration rules.

## 8. HTTP API

Confirmed action routes:

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/ai/actions/{id}` | Retrieve an action |
| `POST` | `/api/ai/actions/{id}/approve` | Approve and execute an action |
| `POST` | `/api/ai/actions/{id}/reject` | Reject an action |

The action controller returns the action response DTO. Consult `AiActionController` and `AiActionResponse` for the exact response fields and status codes.

## 9. Failure and transaction behavior

The approval operation is transactional. If execution fails, the transaction is expected to roll back rather than leave a partially completed customer creation/action update. The service and workflow integration tests exercise failure and state behavior.

## 10. Security boundary and production gap

The current workflow does not bind actions to an authenticated user or enforce action ownership. Before production:
- Add authentication.
- Authorize access to each action.
- Persist and verify the action owner/tenant.
- Ensure only an authorized principal can approve or reject the action.
- Keep backend validation and state checks independent of model prompts.

A system prompt is not a security control. The approval endpoint must enforce authorization even if the model calls a tool incorrectly or a client calls the endpoint directly.
