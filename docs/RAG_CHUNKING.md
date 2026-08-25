# RAG Chunking Strategy (Phase 4)

This document describes the chunking and metadata enrichment strategy implemented in Phase 4 of the PassportSahayak AI project.

## Why Chunking Exists
Large PDF or DOCX documents cannot be directly passed to an LLM due to context window limitations. Chunking divides these large documents into smaller, semantically meaningful pieces (chunks) that can be individually vectorized and retrieved during a semantic search query. This ensures the LLM receives only the most relevant portions of the Knowledge Base.

## Architecture Pipeline
The ingestion pipeline processes documents in the following order:
1. **Parser**: Extracts text and page boundaries.
2. **Metadata Enrichment (Base)**: `ChunkMetadataEnricher` converts parsed pages into Spring AI `Document` objects, attaching document-level metadata and standardizing the `page` metadata key.
3. **TokenTextSplitter**: The `TokenDocumentChunker` uses Spring AI's `TokenTextSplitter` to divide the page-level documents into smaller chunks based on token counts.
4. **ChunkIndex Assignment**: `ChunkMetadataEnricher` assigns a deterministic `chunkIndex` to each final chunk.

## TokenTextSplitter Configuration
The chunking behavior is fully configurable via `application.properties` with the following default properties mapped in `ChunkingProperties.java`:
- `spring.ai.rag.chunking.chunk-size=800`
- `spring.ai.rag.chunking.min-chunk-size-chars=350`
- `spring.ai.rag.chunking.min-chunk-length-to-embed=10`
- `spring.ai.rag.chunking.max-num-chunks=10000`
- `spring.ai.rag.chunking.keep-separator=true`

## Required Metadata Keys
Every final chunk is guaranteed to contain the following metadata keys (values may be `null` if genuinely unavailable in the source):
- `documentCode`: The unique identifier for the document (e.g., KB-PASS-001).
- `title`: The document title.
- `version`: The document version (e.g., v1.0).
- `docType`: The type of document (e.g., POLICY).
- `audience`: The intended audience.
- `classification`: The security classification.
- `effectiveDate`: The effective date of the document.
- `page`: The canonical source page number.
- `section`: The document section (currently set to `null` as reliable extraction is not yet implemented).
- `chunkIndex`: A 1-based sequential index (1, 2, 3...) for the chunks generated from a single document.

## Page Preservation
Spring AI's `TokenTextSplitter` preserves the parent `Document` metadata. By assigning the `page` metadata key *before* splitting, we ensure that every generated chunk inherits the exact page number of its origin. 

## Section Handling
Currently, the `ParsedDocument` does not reliably detect headings or sections. We intentionally do not use regular expressions or LLM inference to guess sections. The `section` metadata key is always populated on the chunks as `null`. This can be enhanced in future phases if reliable section parsing is introduced.

## Deterministic Chunk Indexing
The `chunkIndex` is a simple 1-based index assigned sequentially (`1, 2, 3...`) after the entire document has been split into chunks. This ensures that the same source file, with the same metadata and chunking configuration, will consistently produce the same sequence of chunk indices. We explicitly avoid random UUIDs for this purpose.

## Current Limitations (Phase 4)
- **No Vectorization**: This phase is strictly limited to chunking. No embeddings are generated, and no data is written to the MariaDB VectorStore.
- **Section Extraction**: As noted above, section metadata is currently null.
- **Overlap**: Overlap behavior is delegated to the defaults of the Spring AI `TokenTextSplitter`. No custom overlap strategy is implemented.
