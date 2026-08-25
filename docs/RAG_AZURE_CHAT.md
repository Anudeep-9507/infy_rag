# Phase 11: Azure OpenAI Chat Integration

This document outlines the Phase 11 integration of the Azure OpenAI ChatModel with the PassportSahayak AI RAG pipeline.

## 1. Azure OpenAI Integration

The component responsible for sending queries to Azure OpenAI is `AzureChatService`. It abstracts the underlying model configuration and acts as a bridge between the internal prompt structures and the external LLM.

## 2. Spring AI Version

This implementation targets **Spring AI 1.1.8**. The underlying model interactions are performed via the `ChatModel` API, passing a structured `Prompt` comprising explicit `SystemMessage` and `UserMessage` types.

## 3. Chat Model / Deployment

The application utilizes an existing Azure OpenAI deployment. By default, the chat integration expects a deployment model aligned with `gpt-4o`. Properties injected from the environment govern endpoint and API key assignment, maintaining consistency with existing Spring AI embeddings configurations.

## 4. Prompt / Message Structure

The pipeline transforms the internal `RagPrompt` directly into Spring AI constructs:
*   **System Prompt:** Encapsulated within a `SystemMessage`. Used exclusively for structural and grounding instructions.
*   **User Prompt:** Encapsulated within a `UserMessage`. Contains the user query and the retrieved context.

The system instructions are sent exactly once; there is no concatenation or duplication within the user prompt context.

## 5. Grounding Behavior

This integration preserves the stringent grounding instructions constructed in Phase 10. The LLM is instructed to strictly utilize the provided context, avoid hallucinations, prevent generation of fabricated source metadata, and openly declare when the available context is insufficient. 

## 6. Empty-Prompt Behavior

If the `AzureChatService` receives a `RagPrompt` that is `null` or marked as `empty` (e.g., due to an empty context during retrieval or building), it bypasses the LLM invocation entirely. This fail-safe mechanism saves cost and prevents empty or malformed requests. An appropriate local response is generated and handled by the subsequent orchestration layer.

## 7. Error Handling

Failures during model invocation (e.g., timeouts, authentication failures, or malformed generation) are handled gracefully within the `AzureChatService`.
*   Exceptions are captured, logged, and encapsulated.
*   Stack traces are deliberately hidden from the returned DTO (`RagLlmResponse`).
*   Empty or null text generations are recognized and categorized as a failure.

## 8. Environment Variables

No credentials or keys are hardcoded. The application expects the following configuration to be provided dynamically (e.g., via environment variables):
*   `AZURE_OPENAI_ENDPOINT`
*   `AZURE_OPENAI_API_KEY`
*   `AZURE_OPENAI_CHAT_DEPLOYMENT` (defaults to `gpt-4o`)
*   `AZURE_OPENAI_CHAT_TEMPERATURE` (defaults to `0.0`)

## 9. Integration-Test Activation

A specialized integration test, `AzureChatIntegrationTest`, exists to validate true end-to-end LLM connectivity. 
*   **WARNING: Running this test will incur Azure OpenAI costs and consume tokens.**
*   It is disabled during normal builds (`mvn clean test` / `mvn clean package`).
*   To opt-in and execute this test, provide the system property during invocation:
    `mvn test -Dazure.integration=true`

## 10. Explicit statement that citations are NOT implemented yet

This phase focuses exclusively on retrieving raw textual generation from the LLM based on grounded prompts. **Citations extraction and formulation from model output are explicitly NOT implemented in Phase 11.** 

## 11. Explicit statement that persistence is NOT implemented yet

Interaction persistence (such as storing sessions in `ChatSession`, recording `ChatMessage` logs, or persisting an `AuditLog`) is **explicitly NOT implemented in Phase 11.** These components are deferred to a later orchestration phase.
