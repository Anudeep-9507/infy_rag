package com.passportsahayak.rag.embedding;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AzureEmbeddingService implements EmbeddingService {

    private static final Logger logger = LoggerFactory.getLogger(AzureEmbeddingService.class);
    
    private final EmbeddingModel embeddingModel;
    private static final int EXPECTED_DIMENSIONS = 1536;

    public AzureEmbeddingService(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    @Override
    @RateLimiter(name = "embeddingRateLimiter")
    public List<EmbeddingResult> embed(List<Document> documents) {
        if (documents == null || documents.isEmpty()) {
            logger.warn("Received empty document list for embedding generation.");
            return List.of();
        }

        logger.info("Generating embeddings for {} chunks using Azure OpenAI model.", documents.size());
        
        List<String> contents = documents.stream()
                .map(Document::getText)
                .collect(Collectors.toList());

        EmbeddingRequest request = new EmbeddingRequest(contents, null);
        EmbeddingResponse response = embeddingModel.call(request);
        
        if (response.getResults().size() != documents.size()) {
            throw new IllegalStateException(String.format(
                    "Embedding response size mismatch. Expected %d but got %d", 
                    documents.size(), response.getResults().size()));
        }

        List<EmbeddingResult> results = new ArrayList<>();
        
        for (int i = 0; i < documents.size(); i++) {
            Document doc = documents.get(i);
            float[] output = response.getResults().get(i).getOutput();
            List<Double> embedding = new ArrayList<>(output.length);
            for (float val : output) {
                embedding.add((double) val);
            }
            
            if (embedding.size() != EXPECTED_DIMENSIONS) {
                throw new IllegalStateException(String.format(
                        "Embedding dimension mismatch. Expected %d but got %d", 
                        EXPECTED_DIMENSIONS, embedding.size()));
            }
            
            Map<String, Object> metadata = doc.getMetadata();
            
            results.add(new EmbeddingResult(
                    getString(metadata, "documentCode"),
                    getString(metadata, "version"),
                    getInteger(metadata, "chunkIndex"),
                    getString(metadata, "page"),
                    embedding,
                    metadata
            ));
        }

        logger.info("Successfully generated {} embeddings of dimension {}", results.size(), EXPECTED_DIMENSIONS);
        return results;
    }
    
    private String getString(Map<String, Object> metadata, String key) {
        Object value = metadata.get(key);
        return value != null ? value.toString() : null;
    }
    
    private Integer getInteger(Map<String, Object> metadata, String key) {
        Object value = metadata.get(key);
        if (value instanceof Integer) {
            return (Integer) value;
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }
}
