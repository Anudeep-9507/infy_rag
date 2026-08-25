package com.passportsahayak.rag.embedding;

import org.springframework.ai.document.Document;
import java.util.List;

/**
 * Service for generating embeddings for text and Document chunks.
 */
public interface EmbeddingService {

    /**
     * Generates embeddings for a batch of documents.
     * 
     * @param documents The list of documents/chunks to embed.
     * @return The list of EmbeddingResult objects preserving chunk metadata.
     */
    List<EmbeddingResult> embed(List<Document> documents);
}
