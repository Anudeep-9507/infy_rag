package com.passportsahayak.rag.embedding;

import java.util.List;
import java.util.Map;

/**
 * Represents the result of generating an embedding for a document chunk.
 * Preserves essential metadata to associate the original chunk with the generated embedding vector.
 */
public record EmbeddingResult(
    String documentCode,
    String version,
    Integer chunkIndex,
    String page,
    List<Double> embedding,
    Map<String, Object> metadata
) {
}
