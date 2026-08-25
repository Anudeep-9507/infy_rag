package com.passportsahayak.rag.ingestion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class VectorStoreServiceTest {

    private VectorStore mockVectorStore;
    private VectorStoreService vectorStoreService;

    @BeforeEach
    void setUp() {
        mockVectorStore = Mockito.mock(VectorStore.class);
        vectorStoreService = new VectorStoreService(mockVectorStore);
    }

    @Test
    void testPersist_EmptyList() {
        int count = vectorStoreService.persist(Collections.emptyList());
        assertEquals(0, count);
        verify(mockVectorStore, never()).add(anyList());
    }

    @Test
    void testPersist_NullList() {
        int count = vectorStoreService.persist(null);
        assertEquals(0, count);
        verify(mockVectorStore, never()).add(anyList());
    }

    @Test
    void testPersist_Success() {
        Document doc1 = new Document("content1", Map.of("documentCode", "KB-001"));
        Document doc2 = new Document("content2", Map.of("documentCode", "KB-001"));
        List<Document> docs = List.of(doc1, doc2);

        int count = vectorStoreService.persist(docs);

        assertEquals(2, count);
        verify(mockVectorStore).add(docs);
    }

    @Test
    void testPersist_Failure() {
        Document doc1 = new Document("content1");
        List<Document> docs = List.of(doc1);

        doThrow(new RuntimeException("DB down")).when(mockVectorStore).add(docs);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            vectorStoreService.persist(docs);
        });

        assertEquals("Vector persistence failed: DB down", ex.getMessage());
        verify(mockVectorStore).add(docs);
    }
}
