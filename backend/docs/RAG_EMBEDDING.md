# RAG Embedding Generation

## Architecture

This document describes Phase 5: Embedding Generation of the PassportSahayak AI RAG platform.
The embedding generation phase sits between Document Chunking (Phase 4) and Vector Storage (Phase 6).

## Pipeline Flow

```
Raw Document -> Parser -> Chunker -> VectorStore (Handles Embedding internally) -> MariaDB
```

**Important Architectural Note (Phase 6)**: During standard ingestion, `VectorStore.add()` automatically delegates to the configured `EmbeddingModel` internally. To prevent duplicate Azure API calls, our `DocumentIngestionService` explicitly skips manual `EmbeddingService` invocations before passing the chunks to `VectorStoreService`. The `EmbeddingService` abstraction is preserved for standalone usage and testing.

### Flow

1. **Input**: List of Spring AI `Document` objects (chunks) with preserved metadata.
2. **Processing**: Batch extraction of text contents.
3. **Embedding Service**: The `AzureEmbeddingService` calls the Spring AI `EmbeddingModel` backed by Azure OpenAI.
4. **Resilience**: The call is wrapped in a Resilience4j rate limiter to prevent excessive API load.
5. **Output**: A list of `EmbeddingResult` records, each containing the 1536-dimensional embedding and the preserved metadata.

## Azure OpenAI Embedding Model

The platform uses **text-embedding-3-small** via Azure OpenAI. 
The properties are configured via environment variables and application defaults, keeping secrets out of the codebase.

## Configuration

Required application properties (typically sourced from environment variables):
```properties
spring.ai.azure.openai.api-key=${AZURE_OPENAI_API_KEY:}
spring.ai.azure.openai.endpoint=${AZURE_OPENAI_ENDPOINT:}
spring.ai.azure.openai.embedding.options.deployment-name=${AZURE_OPENAI_EMBEDDING_DEPLOYMENT:text-embedding-3-small}
spring.ai.azure.openai.embedding.options.dimensions=1536
```

## Dimensionality Requirement

The embeddings are strictly required to be **1536-dimensional vectors**.
The implementation verifies the dimension for every returned vector and actively throws an `IllegalStateException` if a dimension mismatch is detected, preventing corrupted data from being indexed later.

## EmbeddingService Abstraction

The `EmbeddingService` interface defines a simple contract:
```java
List<EmbeddingResult> embed(List<Document> documents);
```
The implementation (`AzureEmbeddingService`) abstracts away Spring AI specifics, batch processing, and dimension validation, providing an easy-to-use API to the rest of the application.

## Batch Behavior

`AzureEmbeddingService` uses Spring AI's native batch embedding support by passing a list of text contents into the `EmbeddingRequest`. This approach reduces HTTP requests to Azure compared to sequential individual calls.

## Rate Limiting

A dedicated Resilience4j RateLimiter instance (`embeddingRateLimiter`) protects the embedding generation layer:
- `limitForPeriod`: 50
- `limitRefreshPeriod`: 1s
- `timeoutDuration`: 5s

## Error Handling

- **Empty Inputs**: Gracefully returns an empty list without calling the model.
- **Dimension Mismatch**: Throws an `IllegalStateException`.
- **Response Size Mismatch**: Throws an `IllegalStateException` if the number of embeddings returned does not match the number of chunks passed.
- **API Errors**: Transparently bubble up to be handled by the caller or global exception handlers.

## Testing Strategy

- **Mocked Unit Tests**: The default Maven test suite (`mvn clean test`) runs `AzureEmbeddingServiceTest`, which extensively mocks `EmbeddingModel` to ensure tests are fast, deterministic, and free of live credentials.
- **Live Integration Tests**: An optional test `AzureEmbeddingIntegrationTest` uses an actual KB chunk and real Azure credentials, executed only when `-Dazure.integration=true` is provided.

## Vector Persistence (Phase 6)

> **Important**: This phase **does not** include storing the generated embeddings. VectorStore addition, MariaDB persistence, similarity search, and LLM chat features are entirely omitted here and belong exclusively to Phase 6 and beyond.
