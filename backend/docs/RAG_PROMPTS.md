# RAG Prompts

The PassportSahayak AI system uses structured StringTemplate (`.st`) files for deterministic, repeatable, and maintainable prompt engineering. These prompts guide the Azure OpenAI model through all stages of the RAG pipeline.

## Prompt Templates Location

All prompt templates are located in `src/main/resources/prompts/`.

## 1. Query Transformation Prompts

These prompts are used by the `QueryTransformationService` to prepare the user's input before it reaches the Vector Store.

### `query-rewrite.st`
*   **Purpose**: Contextualizes the latest query based on the conversational history.
*   **Input**: `history` (recent messages), `query` (latest user input).
*   **Output**: A standalone, grammatically complete question.

### `query-compression.st`
*   **Purpose**: Extracts core keywords from the rewritten query.
*   **Input**: `query`
*   **Output**: Condense keyword string (e.g., "fees fresh passport").

### `query-translation.st`
*   **Purpose**: Translates non-English queries into English.
*   **Input**: `query`
*   **Output**: English translation of the query.

### `multi-query-expansion.st`
*   **Purpose**: Generates semantic variations of the processed query.
*   **Input**: `query`
*   **Output**: JSON array containing exactly 3 query variations (synonyms, different phrasing).

## 2. Final Generation Prompts

These prompts are used by the `RagChatService` to generate the final response to the user.

### `rag-system.st`
*   **Purpose**: Establishes the persona, tone, and strict grounding rules (no hallucination, no outside knowledge) for the AI assistant.
*   **Input**: None.
*   **Key Rules**:
    *   Act as PassportSahayak AI.
    *   Base answers strictly on the provided context.
    *   Do not fabricate information.
    *   Provide polite, professional responses.

### `rag-user.st`
*   **Purpose**: Injects the retrieved documents and the final processed user query into the context window for generation.
*   **Input**: 
    *   `context`: A concatenated string of the retrieved and authorized document chunks.
    *   `question`: The user's original (but PII-redacted) query.
    *   `history`: (Optional) recent conversational context.
*   **Format**: Clearly delimits the `<CONTEXT>` and `<USER_QUESTION>` to prevent prompt injection or confusion by the model.
