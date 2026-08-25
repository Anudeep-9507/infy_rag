package com.passportsahayak.rag.embedding;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.embedding.EmbeddingResponseMetadata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AzureEmbeddingServiceTest {

    private EmbeddingModel mockEmbeddingModel;
    private AzureEmbeddingService embeddingService;

    @BeforeEach
    void setUp() {
        mockEmbeddingModel = mock(EmbeddingModel.class);
        embeddingService = new AzureEmbeddingService(mockEmbeddingModel);
    }

    @Test
    void testEmptyInputDoesNotCallModel() {
        List<EmbeddingResult> results = embeddingService.embed(Collections.emptyList());
        
        assertTrue(results.isEmpty());
        verify(mockEmbeddingModel, never()).call(any(EmbeddingRequest.class));
    }

    @Test
    void testNullInputDoesNotCallModel() {
        List<EmbeddingResult> results = embeddingService.embed(null);
        
        assertTrue(results.isEmpty());
        verify(mockEmbeddingModel, never()).call(any(EmbeddingRequest.class));
    }

    @Test
    void testValidInputGeneratesEmbeddingsAndPreservesMetadata() {
        // Arrange
        Document doc1 = new Document("Test chunk 1", Map.of(
                "documentCode", "DOC-001",
                "version", "1.0",
                "chunkIndex", 1,
                "page", "1"
        ));
        
        Document doc2 = new Document("Test chunk 2", Map.of(
                "documentCode", "DOC-001",
                "version", "1.0",
                "chunkIndex", 2,
                "page", "1"
        ));
        
        List<Document> inputDocuments = List.of(doc1, doc2);

        float[] mockVector = new float[1536];
        for (int i = 0; i < 1536; i++) {
            mockVector[i] = 0.1f;
        }
        
        Embedding embedding1 = new Embedding(mockVector, 0);
        Embedding embedding2 = new Embedding(mockVector, 1);
        
        EmbeddingResponse mockResponse = new EmbeddingResponse(
                List.of(embedding1, embedding2),
                new EmbeddingResponseMetadata()
        );
        
        when(mockEmbeddingModel.call(any(EmbeddingRequest.class))).thenReturn(mockResponse);

        // Act
        List<EmbeddingResult> results = embeddingService.embed(inputDocuments);

        // Assert
        assertEquals(2, results.size());
        
        ArgumentCaptor<EmbeddingRequest> requestCaptor = ArgumentCaptor.forClass(EmbeddingRequest.class);
        verify(mockEmbeddingModel, times(1)).call(requestCaptor.capture());
        
        EmbeddingRequest capturedRequest = requestCaptor.getValue();
        assertEquals(2, capturedRequest.getInstructions().size());
        assertEquals("Test chunk 1", capturedRequest.getInstructions().get(0));
        assertEquals("Test chunk 2", capturedRequest.getInstructions().get(1));
        
        EmbeddingResult res1 = results.get(0);
        assertEquals("DOC-001", res1.documentCode());
        assertEquals(1, res1.chunkIndex());
        assertEquals("1", res1.page());
        assertEquals(1536, res1.embedding().size());
    }

    @Test
    void testDimensionMismatchThrowsException() {
        // Arrange
        Document doc = new Document("Test chunk", Map.of());
        
        float[] invalidVector = new float[1024];
        for (int i = 0; i < 1024; i++) { // Invalid dimension
            invalidVector[i] = 0.1f;
        }
        
        Embedding embedding = new Embedding(invalidVector, 0);
        EmbeddingResponse mockResponse = new EmbeddingResponse(
                List.of(embedding),
                new EmbeddingResponseMetadata()
        );
        
        when(mockEmbeddingModel.call(any(EmbeddingRequest.class))).thenReturn(mockResponse);

        // Act & Assert
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            embeddingService.embed(List.of(doc));
        });
        
        assertTrue(exception.getMessage().contains("Expected 1536 but got 1024"));
    }
}
