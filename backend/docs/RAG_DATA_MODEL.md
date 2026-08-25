# PassportSahayak AI - RAG Data Model

This document outlines the database strategy and data model specifically concerning the RAG (Retrieval-Augmented Generation) pipeline and Knowledge Base.

## 1. RAG Domain Separation

The RAG architecture introduces two distinct storage requirements:
1. **Relational Metadata**: Application-level tracking of documents, versions, audiences, and workflow status.
2. **Vector Data**: The mathematical embeddings and associated chunk text for similarity search.

We have adopted a strict separation of concerns for these requirements.

## 2. Relational Metadata (JPA)

The `KbDocument` JPA entity represents the authoritative state of a knowledge base document in the application.

### KbDocument
- `id` (UUID): Internal application identifier.
- `documentCode`: The business identifier (e.g., `KB-PASS-001`).
- `title`: Human-readable title.
- `version`: Document version (e.g., `v1.0`).
- `status`: Lifecycle state (`DRAFT`, `ACTIVE`, `ARCHIVED`, `FAILED`).
- `audience`: Target audience (`APPLICANT`, `OFFICIAL`, `ADMIN`).
- `classification`: Content sensitivity.
- `documentType`: Category (e.g., `POLICY`, `FAQ`).

**Versioning Strategy**: A new document version does not overwrite the old one. They exist as separate rows identified by `(documentCode, version)`. Duplicate prevention is enforced at the DB level via constraints and in the Ingestion service.

## 3. Vector Storage (Spring AI VectorStore)

**Crucial Architecture Decision**: We do NOT maintain a custom `KbChunk` JPA entity with a raw `byte[]` or string embedding column.

Instead, we delegate vector storage entirely to **Spring AI's MariaDB VectorStore**.

Spring AI will automatically provision its required schema (typically a `vector_store` table) which will contain:
- `id` (UUID)
- `content` (TEXT)
- `metadata` (JSON)
- `embedding` (VECTOR)

### Chunk Metadata Mapping

When a document is chunked during ingestion (Phase 4), the application will construct `org.springframework.ai.document.Document` objects. The relational fields from `KbDocument` will be injected into the Spring AI document's `metadata` map:

```json
{
  "documentCode": "KB-PASS-001",
  "title": "Passport Reissue Guidelines",
  "version": "v1.0",
  "documentType": "POLICY",
  "audience": "APPLICANT",
  "classification": "PUBLIC",
  "effectiveDate": "2024-01-01",
  "page": 2,
  "section": "3.1",
  "chunkIndex": 4
}
```

This ensures the vector store contains all necessary attributes to perform metadata-filtered similarity searches (e.g., retrieving only documents meant for `APPLICANT` audience).

## 4. DTO Concepts for Retrieval

While full implementation is reserved for later phases, the following concepts illustrate the intended flow:

### RetrievedChunk
During retrieval (Phase 6), Spring AI will return `Document` objects. The application will map these into a domain DTO:
- `chunkId`
- `documentCode`
- `title`
- `version`
- `documentType`
- `audience`
- `classification`
- `effectiveDate`
- `page`
- `section`
- `chunkIndex`
- `content`
- `similarityScore` (provided by the VectorStore)

### RagResponse & Citation
The final response returned to the frontend will encapsulate the LLM's generated answer along with structural citations derived from the `RetrievedChunk`s.

```java
public class RagResponse {
    private String answer;
    private List<Citation> citations;
}

public class Citation {
    private String documentCode;
    private String title;
    private String version;
    private String section;
    private Integer page;
}
```

## 5. Traceability and Audit

To monitor RAG usage, trace queries, and ensure security compliance:

- **ChatSession**: Groups a series of interactions (Prompts/Responses) for a specific User.
- **ChatMessage**: Stores individual messages (USER, ASSISTANT). It includes a `citations` field (persisted as JSON/TEXT) to record which documents grounded a specific assistant response.
- **AuditLog**: Provides systemic traceability for actions like Document Uploads, Version Changes, and security events. User identification relies on a `UUID` reference to avoid tight coupling with the Phase 14 Security implementation.
