# RAG Query Transformation

The Query Transformation layer sits between PII redaction and context retrieval in the PassportSahayak RAG pipeline. It enhances the redacted user query to improve document retrieval accuracy, particularly for follow-up questions and ambiguous inputs.

## Transformations

The `QueryTransformationService` applies a chain of transformations in the following order:

1.  **Rewrite (Contextualization)**: 
    *   **Transformer**: `RewriteQueryTransformer`
    *   **Purpose**: Resolves pronouns and ambiguous references by incorporating the recent conversation history (the last 10 messages).
    *   **Prompt**: `query-rewrite.st`
    *   **Example**: 
        *   History: "What is a fresh passport?" -> "A new passport application."
        *   User Query: "What are the fees for it?" -> "What are the fees for a fresh passport application?"

2.  **Compression (Condensation)**:
    *   **Transformer**: `CompressionQueryTransformer`
    *   **Purpose**: Removes filler words, politeness markers, and conversational noise to distill the query into its core keywords.
    *   **Prompt**: `query-compression.st`
    *   **Example**: "Could you please tell me the fees for a fresh passport application?" -> "fees fresh passport application"

3.  **Translation (English Normalization)**:
    *   **Transformer**: `TranslationQueryTransformer`
    *   **Purpose**: Translates queries in non-English languages (e.g., Hindi, regional dialects) or transliterated text into standard English for optimal vector search.
    *   **Prompt**: `query-translation.st`
    *   **Example**: "Passport ka renewal kitne din me hota hai?" -> "How many days for passport renewal?"

4.  **Multi-Query Expansion**:
    *   **Transformer**: `MultiQueryExpanderTransformer`
    *   **Purpose**: Generates 3 semantic variations (synonyms, related concepts) of the final processed query. This helps overcome vocabulary mismatches between the user's phrasing and the embedded documents.
    *   **Prompt**: `multi-query-expansion.st`
    *   **Result**: Returns a `List<String>` of multiple queries to be executed concurrently or sequentially against the Vector Store.

## Integration with Retrieval

The `RetrievalService` has been updated to accept `List<String>` instead of a single query string. It executes a similarity search for *each* generated query in the list, then deduplicates the resulting chunks using their `documentCode` or internal IDs before applying the final `topK` filter.
