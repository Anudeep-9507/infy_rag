# RAG Architecture

## 1. RAG Component Diagram
```mermaid
graph TD
    A[User Query] --> B[PII Redaction Service]
    B --> C[Query Transformation Service]
    C --> D[Embedding Service]
    D --> E[MariaDB Vector Search]
    E -->|Similarity >= 0.5 & Audience Filter| F[Context Builder]
    F -->|Empty Context Check| G[Prompt Builder]
    G --> H[Azure OpenAI LLM]
    H --> I[Citation Builder]
    I --> J[Grounded Response]
    
    F -.->|If empty| K[Fallback Response]
```

## 2. Ingestion Flow
1. Admin uploads PDF/DOCX via `POST /kb/ingest`.
2. Document is parsed and text is extracted.
3. Text is cleaned and split into chunks using a text splitter.
4. Each chunk is assigned metadata (document code, title, version, page, section, audience, classification).
5. Embeddings are generated via Spring AI embedding model.
6. Vectors and metadata are persisted in the MariaDB Vector database.

## 3. Retrieval Flow
1. Embed the user's transformed query.
2. Perform Cosine Similarity search in MariaDB.
3. Discard any chunks with a similarity score < `0.5`.
4. Return the valid candidate chunks.

## 4. Role-Based Retrieval (Audience Filtering)
Retrieval incorporates a metadata filter based on the authenticated user's role:
- **APPLICANT**: Metadata filter `audience == 'APPLICANT'`
- **OFFICIAL**: Metadata filter `audience IN ('APPLICANT', 'OFFICIAL')`
- **ADMIN**: Access to all for administration purposes.
This ensures Official-only KB information is never retrieved for an Applicant.

## 5. PII Flow
Before generating embeddings or sending prompts:
1. Query string passes through `PIIRedactionService`.
2. Regex patterns detect ARN, Passport, Aadhaar, PAN, Phone, Email, Address, and DOB.
3. Detected strings are replaced with safe tokens (e.g., `[ARN-REDACTED]`).
4. The redacted query continues through the pipeline.

## 6. Prompt and Context Flow
- **Context Builder**: Joins retrieved chunks into a context block.
- **Empty-Context Handling**: If Context Builder receives no valid chunks (or after filtering, none remain), the process halts. The LLM is NOT called. A fallback response `"No matching policy found. Please contact your nearest PSK/RPO."` with `escalated = true` is immediately returned.
- **Prompt Builder**: Injects the built context and the user query into a strict system prompt instructing the LLM to answer only using the provided context.

## 7. Citation Flow
1. LLM provides a grounded answer.
2. `CitationBuilder` extracts the metadata from the chunks used in the `ContextBuilder`.
3. The response JSON is enriched with source references including `documentCode`, `title`, `version`, `page`, and `section`.

## 8. Database / Vector Storage Design
- Use MariaDB 11.8+ `VECTOR` datatype.
- `KbChunk` table stores `id`, `document_id`, `content`, `embedding` (vector), and `metadata` (JSON).

## 9. Testing Strategy
Unit tests will mock Azure OpenAI to ensure independence. We will validate:
- Proper redaction of 8 PII types.
- Fallback triggered on empty context.
- Threshold filtering working (low similarity chunks ignored).
- Role-based retrieval filtering Official documents from Applicants.
