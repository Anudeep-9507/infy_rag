# RAG Streaming Chat Architecture

PassportSahayak supports Server-Sent Events (SSE) to stream chunks of text back to the client as the Azure OpenAI model generates them, improving perceived latency for the user.

## Core Flow

The streaming pipeline follows these steps:

1.  **Request Handling**: 
    The `POST /ai/passport/chat/async` endpoint accepts a standard `ChatRequest`. It returns a `Flux<ServerSentEvent<String>>`.

2.  **RAG Preparation (Synchronous)**: 
    The initial RAG phases (PII redaction, Query Transformation, Vector Retrieval, and Prompt Building) execute synchronously because they depend on discrete API calls to the LLM (for query rewriting) and the Vector Store, and require the complete context to be built.

3.  **LLM Streaming Execution**:
    The `AzureChatService` calls `chatModel.stream(prompt)` which returns a `Flux<ChatResponse>`.

4.  **Event Processing**:
    The `RagChatService` maps the `Flux<ChatResponse>` into a `Flux<ServerSentEvent<String>>`. 
    *   It extracts the `token` from `chatResponse.getResult().getOutput().getText()`.
    *   It emits intermediate events named `token` containing the partial text chunk.
    *   It maintains a `StringBuilder` to accumulate the full response.

5.  **Completion & Post-processing**:
    Once the token stream completes (`doOnComplete`), the system:
    *   Evaluates the full response text.
    *   Determines if the response was a "Fallback" (e.g., due to safety filters or lack of context).
    *   Constructs the final `RagResponse` object containing the full text and deterministic citations.
    *   Persists the `ChatMessage` instances (user query and AI response) and `AuditLog` records to the database asynchronously or at the end of the stream lifecycle.
    *   Emits a final `citations` event containing the JSON representation of the final `RagResponse`.
    *   Emits a `complete` event to signal closure.

6.  **Error Handling**:
    If an error occurs during streaming (`doOnError`), an `error` event is emitted, and fallback responses are generated and audited.

## SSE Event Types

*   `token`: Partial response text.
*   `citations`: Final JSON payload containing the complete `RagResponse` with citations.
*   `complete`: Signals the end of the stream.
*   `error`: Emitted if the generation fails midway.
