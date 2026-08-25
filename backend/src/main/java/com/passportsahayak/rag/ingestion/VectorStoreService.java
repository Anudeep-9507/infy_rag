package com.passportsahayak.rag.ingestion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VectorStoreService {

    private static final Logger logger = LoggerFactory.getLogger(VectorStoreService.class);

    private final VectorStore vectorStore;

    @Autowired
    public VectorStoreService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /**
     * Persists the given documents to the underlying VectorStore.
     * 
     * Note: Spring AI's VectorStore.add() automatically delegates to the configured 
     * EmbeddingModel internally. Therefore, this service does NOT explicitly call 
     * EmbeddingService to prevent double embedding.
     * 
     * @param documents The list of chunked documents to persist.
     * @return The number of vectors successfully stored. If add() completes normally, 
     *         it is assumed all vectors in the batch were stored.
     * @throws RuntimeException if the underlying vector persistence fails.
     */
    public int persist(List<Document> documents) {
        if (documents == null || documents.isEmpty()) {
            return 0;
        }

        try {
            logger.info("Attempting to persist {} documents to VectorStore.", documents.size());
            // This is the explicit boundary. VectorStore.add() does both embedding and storage.
            vectorStore.add(documents);
            
            // If add() does not throw an exception, we assume full success for the batch.
            logger.info("Successfully persisted {} documents to VectorStore.", documents.size());
            return documents.size();
        } catch (Exception e) {
            logger.error("Failed to persist documents to VectorStore.", e);
            // We propagate the exception so the caller can mark the ingestion as FAILED.
            // We do not return a partial count, as Spring AI doesn't return partial success information here.
            throw new RuntimeException("Vector persistence failed: " + e.getMessage(), e);
        }
    }
}
