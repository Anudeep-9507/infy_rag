# Session Traceability & Audit Logging

## Overview
Phase 15 introduces session traceability and basic audit logging for the synchronous RAG chat API (`POST /ai/passport/chat/sync`). This guarantees that every request and generated response can be traced end-to-end to a specific conversational session and audited appropriately without introducing a complex security/authentication framework.

## Session Lifecycle (sessionId)
1. **New Sessions**: If a request does not contain a `sessionId`, a new UUID is generated. A `ChatSession` record is persisted in the database with status `ACTIVE`. The UUID is returned in the `RagResponse`.
2. **Session Reuse**: If a request provides a valid UUID `sessionId`, the corresponding `ChatSession` is loaded. The session's `updatedAt` timestamp is updated, keeping the conversation tied to a single traceability identifier.
3. **Invalid Sessions**: Invalid UUID strings, or non-existent session UUIDs will return a `400 Bad Request`.
4. **Session Limitations**:
   - There is NO expiration or automatic deletion mechanism.
   - Sessions are purely for correlation, not access control.

## ChatMessage Persistence & PII Protection
- The raw user query is **never** persisted directly if it contains Personally Identifiable Information (PII).
- The query passes through the `PIIRedactionService` first.
- The **USER** `ChatMessage` persisted in the database contains the **REDACTED** query.
- The **ASSISTANT** `ChatMessage` persisted contains the final answer text returned to the user, and standard citation metadata in serialized JSON format (if available).

## Audit Logging
The `AuditLog` entity captures important events during the request lifecycle. Three primary events are audited for every request:
1. `CHAT_REQUEST`: Logs the incoming request with role information.
2. `RETRIEVAL`: Logs the number of retrieved chunks from the vector store.
3. `CHAT_RESPONSE`: Logs the success or error status of the response and number of citations.

**TraceId Behavior**: A single UUID trace ID is used to correlate all `AuditLog` records for a single request, whether provided via the `X-Correlation-Id` header or generated automatically.

**Security Constraints**:
- Raw PII is not logged.
- Full context blocks and generated prompts are not logged.
- Exceptions during retrieval or LLM execution create an error-level `CHAT_RESPONSE` audit record, but the internal exception stack trace is not exposed to the user.

## Demo Role Limitations
The `X-User-Role` header continues to serve purely as a demo role selector (APPLICANT, OFFICIAL, ADMIN). It does **NOT** authenticate users, and no `User` entities or JWT tokens are created. The `AuditLog` records are not tied to verified authenticated users.
