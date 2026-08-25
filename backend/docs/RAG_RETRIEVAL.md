# Phase 7: RAG Retrieval

## Architecture
The retrieval pipeline is strictly focused on vector search, similarity thresholding, and audience authorization filtering. It receives a query, fetches candidate documents from the MariaDB Vector Store using Spring AI, and processes them deterministically before returning a curated `List<RetrievedChunk>`.

**Crucially, this phase contains:**
- NO LLM calls
- NO ContextBuilder/PromptBuilder integration
- NO PII redaction
- NO Query transformation

## Spring AI 1.1.8 VectorStore Integration
The `RetrievalService` utilizes Spring AI's native `VectorStore.similaritySearch(SearchRequest)` mechanism.
By inspecting the actual Spring AI 1.1.8 API, we verified that `org.springframework.ai.document.Document` explicitly exposes a `getScore()` method returning a `Double`. This value natively represents the similarity score provided by the VectorStore and is mapped directly into `RetrievedChunk.similarityScore` without manual mathematical conversion.

## Similarity Threshold (>= 0.5)
We enforce a strict `similarityScore >= 0.5` rule. 
This is handled via a **defense-in-depth** strategy:
1. At the query level: `SearchRequest.builder().similarityThreshold(0.5d).build()`.
2. At the application level: `document.getScore() != null && document.getScore() >= 0.5`.

## Audience Rules
Candidate results undergo an application-side authorization filter:
- **APPLICANT**: Receives only `audience == APPLICANT` chunks.
- **OFFICIAL**: Receives `audience == APPLICANT` OR `audience == OFFICIAL` chunks.
- **ADMIN**: Bypasses the audience filter (receives all valid chunks).
- **UNKNOWN**: Categorically denied. This label never grants access to any role.

## Candidate Pool Strategy & Top-K Order
To prevent authorization filtering from discarding authorized chunks because unauthorized chunks consumed the `topK` quota at the database layer, we employ an over-fetching strategy:
- `candidatePoolSize = Math.max(100, topK * 10)`
- This sufficiently large candidate pool ensures enough results exist before application-side filtering.
- After threshold and audience filtering, results are deterministically ordered and *only then* limited to the final `topK`.

## Deterministic Ordering
Results are strictly ordered by:
1. `similarityScore` (Descending)
2. `documentCode` (Ascending)
3. `version` (Ascending)
4. `page` (Ascending)
5. `chunkIndex` (Ascending)

## RetrievedChunk Model
The retrieval layer securely maps internal `Document` representations to a safe `RetrievedChunk` DTO object that never exposes raw database entities or raw Spring AI Documents to the rest of the application.
