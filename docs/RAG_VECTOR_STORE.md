# RAG Vector Store (Phase 6)

## Architecture Overview
The PassportSahayak AI platform delegates vector persistence to Spring AI's `VectorStore` abstraction, specifically using the `spring-ai-starter-vector-store-mariadb` dependency.

The pipeline for ingestion concludes as follows:
```
Chunked Documents → VectorStoreService → VectorStore.add() → (Internal Embedding Generation) → MariaDB VECTOR Storage
```

## Spring AI 1.1.8 Configuration
Configuration in `application.properties`:
- `spring.ai.vectorstore.mariadb.initialize-schema=true`: Ensures that the `vector_store` table is created if it does not exist.
- `spring.ai.vectorstore.mariadb.distance-type=COSINE`: We strictly use Cosine Similarity for retrieval.
- `spring.ai.vectorstore.mariadb.dimensions=1536`: The target embedding dimension is 1536, aligning with `text-embedding-3-small`.
- `spring.ai.vectorstore.mariadb.remove-existing-vector-store-table=false`: Prevents accidental deletion of the vector table upon startup.

## Metadata Persistence
Every document passed to the `VectorStore` contains essential metadata in its `metadata` map. Spring AI's `MariaDbVectorStore` serializes this into a JSON column, preserving fields such as:
- `documentCode`
- `version`
- `title`
- `docType`
- `audience`
- `classification`
- `effectiveDate`
- `page`
- `section`
- `chunkIndex`

## Embedding Behavior
In Spring AI 1.1.8, `VectorStore.add(List<Document>)` automatically routes the provided documents through the globally configured `EmbeddingModel` to generate embeddings before inserting them into MariaDB. To prevent **duplicate embeddings** and redundant Azure API calls, our `DocumentIngestionService` skips explicit calls to the Phase 5 `EmbeddingService` during standard ingestion, relying solely on `VectorStore` to handle both embedding and storage in one pass.

## Duplicate Ingestion Strategy
Duplicate vectors are avoided by enforcing uniqueness at the `KbDocument` level `(documentCode, version)`. If a given document version is already marked as `ACTIVE` (or even `DRAFT` from a prior attempt), the ingestion service immediately rejects the new request. Thus, no similarity-based duplicate detection is required at the VectorStore level.

## Persistence Boundaries and Failures
`KbDocument` persistence (via JPA) and `VectorStore` persistence are distinct operations that are **not** covered by a single distributed transaction. 
- If `VectorStore.add()` succeeds, the document status is updated to `ACTIVE`.
- If `VectorStore.add()` throws an exception, the document status is updated to `FAILED`.
- **Partial Persistence Limitation**: `VectorStore.add()` does not inherently provide atomicity guarantees for partial batch failures. If it fails midway, some vectors may be written while others are not, but the parent `KbDocument` will correctly be flagged as `FAILED`.

## Integration Testing
The `MariaDbVectorStoreIntegrationTest` requires a running MariaDB instance configured for vector support. By default, it is skipped during `mvn clean test`. It is activated exclusively by setting the environment variable `ENABLE_MARIADB_INTEGRATION_TESTS=true`. 

## Note on Phase 7
Similarity search, filtering by audience/role, and actual context retrieval are deliberately excluded from this architecture phase and will be implemented in Phase 7.
