package com.passportsahayak.rag.prompt;

import com.passportsahayak.rag.retrieval.RetrievedChunk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ContextBuilderTest {

    private ContextBuilder contextBuilder;

    @BeforeEach
    void setUp() {
        contextBuilder = new ContextBuilder();
    }

    @Test
    void buildContext_WithValidSingleChunk_ShouldProduceValidContext() {
        RetrievedChunk chunk = new RetrievedChunk();
        chunk.setDocumentCode("DOC-001");
        chunk.setTitle("Test Doc");
        chunk.setVersion("1.0");
        chunk.setDocType("Policy");
        chunk.setAudience("Internal");
        chunk.setClassification("Confidential");
        chunk.setEffectiveDate("2024-01-01");
        chunk.setPage(1);
        chunk.setSection("Introduction");
        chunk.setChunkIndex(10);
        chunk.setContent("This is test content.");

        List<RetrievedChunk> chunks = Collections.singletonList(chunk);

        RagContext result = contextBuilder.buildContext(chunks);

        assertFalse(result.isEmpty());
        assertEquals(1, result.getChunksUsed().size());
        assertTrue(result.getContextText().contains("--- SOURCE 1 ---"));
        assertTrue(result.getContextText().contains("Document Code: DOC-001"));
        assertTrue(result.getContextText().contains("Title: Test Doc"));
        assertTrue(result.getContextText().contains("Version: 1.0"));
        assertTrue(result.getContextText().contains("Document Type: Policy"));
        assertTrue(result.getContextText().contains("Audience: Internal"));
        assertTrue(result.getContextText().contains("Classification: Confidential"));
        assertTrue(result.getContextText().contains("Effective Date: 2024-01-01"));
        assertTrue(result.getContextText().contains("Page: 1"));
        assertTrue(result.getContextText().contains("Section: Introduction"));
        assertTrue(result.getContextText().contains("Chunk Index: 10"));
        assertTrue(result.getContextText().contains("This is test content."));
    }

    @Test
    void buildContext_WithMultipleChunks_ShouldPreserveOrder() {
        RetrievedChunk chunk1 = new RetrievedChunk();
        chunk1.setDocumentCode("DOC-1");
        chunk1.setContent("Content 1");

        RetrievedChunk chunk2 = new RetrievedChunk();
        chunk2.setDocumentCode("DOC-2");
        chunk2.setContent("Content 2");

        List<RetrievedChunk> chunks = new ArrayList<>();
        chunks.add(chunk1);
        chunks.add(chunk2);

        RagContext result = contextBuilder.buildContext(chunks);

        assertFalse(result.isEmpty());
        assertEquals(2, result.getChunksUsed().size());
        assertEquals(chunk1, result.getChunksUsed().get(0));
        assertEquals(chunk2, result.getChunksUsed().get(1));

        String contextText = result.getContextText();
        int idx1 = contextText.indexOf("--- SOURCE 1 ---");
        int idx2 = contextText.indexOf("--- SOURCE 2 ---");
        
        assertTrue(idx1 < idx2, "Source 1 must appear before Source 2");
        assertTrue(contextText.contains("Document Code: DOC-1"));
        assertTrue(contextText.contains("Document Code: DOC-2"));
    }

    @Test
    void buildContext_WithMissingMetadata_ShouldUseNA() {
        RetrievedChunk chunk = new RetrievedChunk();
        chunk.setContent("Test Content");
        // All metadata fields are null

        List<RetrievedChunk> chunks = Collections.singletonList(chunk);
        RagContext result = contextBuilder.buildContext(chunks);

        String text = result.getContextText();
        assertTrue(text.contains("Document Code: N/A"));
        assertTrue(text.contains("Title: N/A"));
        assertTrue(text.contains("Page: N/A"));
        assertTrue(text.contains("Chunk Index: N/A"));
        assertTrue(text.contains("Content:\nTest Content"));
    }

    @Test
    void buildContext_WithEmptyList_ShouldReturnEmptyContext() {
        RagContext result = contextBuilder.buildContext(Collections.emptyList());

        assertTrue(result.isEmpty());
        assertTrue(result.getChunksUsed().isEmpty());
        assertEquals("", result.getContextText());
    }

    @Test
    void buildContext_WithNullList_ShouldReturnEmptyContext() {
        RagContext result = contextBuilder.buildContext(null);

        assertTrue(result.isEmpty());
        assertTrue(result.getChunksUsed().isEmpty());
        assertEquals("", result.getContextText());
    }

    @Test
    void buildContext_ShouldNotMutateInputList() {
        RetrievedChunk chunk = new RetrievedChunk();
        chunk.setContent("Content");
        
        List<RetrievedChunk> originalList = new ArrayList<>();
        originalList.add(chunk);
        
        List<RetrievedChunk> inputList = new ArrayList<>(originalList);

        contextBuilder.buildContext(inputList);

        assertEquals(originalList, inputList, "Input list should not be modified");
        assertEquals(1, inputList.size());
    }
}
