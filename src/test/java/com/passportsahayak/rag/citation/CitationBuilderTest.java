package com.passportsahayak.rag.citation;

import com.passportsahayak.rag.retrieval.RetrievedChunk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CitationBuilderTest {

    private CitationBuilder citationBuilder;

    @BeforeEach
    void setUp() {
        citationBuilder = new CitationBuilder();
    }

    @Test
    void buildCitations_singleChunk_createsOneCitation() {
        RetrievedChunk chunk = createChunk("KB-001", "Title A", "1.0", 1, "Sec-A");
        
        List<Citation> citations = citationBuilder.buildCitations(Collections.singletonList(chunk));
        
        assertEquals(1, citations.size());
        Citation citation = citations.get(0);
        assertEquals("KB-001", citation.getDocumentCode());
        assertEquals("Title A", citation.getTitle());
        assertEquals("1.0", citation.getVersion());
        assertEquals(1, citation.getPage());
        assertEquals("Sec-A", citation.getSection());
    }

    @Test
    void buildCitations_multipleChunks_deterministicOrder() {
        RetrievedChunk chunk1 = createChunk("KB-001", "Title A", "1.0", 1, "Sec-A");
        RetrievedChunk chunk2 = createChunk("KB-002", "Title B", "2.0", 2, "Sec-B");
        
        List<Citation> citations = citationBuilder.buildCitations(Arrays.asList(chunk1, chunk2));
        
        assertEquals(2, citations.size());
        assertEquals("KB-001", citations.get(0).getDocumentCode());
        assertEquals("KB-002", citations.get(1).getDocumentCode());
    }

    @Test
    void buildCitations_duplicateSources_deduplicates() {
        RetrievedChunk chunk1 = createChunk("KB-001", "Title A", "1.0", 1, "Sec-A");
        RetrievedChunk chunk2 = createChunk("KB-001", "Title A", "1.0", 1, "Sec-A");
        RetrievedChunk chunk3 = createChunk("KB-001", "Title A", "1.0", 3, "Sec-B");
        
        List<Citation> citations = citationBuilder.buildCitations(Arrays.asList(chunk1, chunk2, chunk3));
        
        assertEquals(2, citations.size());
        assertEquals(1, citations.get(0).getPage());
        assertEquals("Sec-A", citations.get(0).getSection());
        assertEquals(3, citations.get(1).getPage());
        assertEquals("Sec-B", citations.get(1).getSection());
    }

    @Test
    void buildCitations_differentPages_differentCitations() {
        RetrievedChunk chunk1 = createChunk("KB-001", "Title A", "1.0", 1, "Sec-A");
        RetrievedChunk chunk2 = createChunk("KB-001", "Title A", "1.0", 2, "Sec-A");
        
        List<Citation> citations = citationBuilder.buildCitations(Arrays.asList(chunk1, chunk2));
        
        assertEquals(2, citations.size());
    }

    @Test
    void buildCitations_differentSections_differentCitations() {
        RetrievedChunk chunk1 = createChunk("KB-001", "Title A", "1.0", 1, "Sec-A");
        RetrievedChunk chunk2 = createChunk("KB-001", "Title A", "1.0", 1, "Sec-B");
        
        List<Citation> citations = citationBuilder.buildCitations(Arrays.asList(chunk1, chunk2));
        
        assertEquals(2, citations.size());
    }

    @Test
    void buildCitations_missingMetadata_handledSafely() {
        RetrievedChunk chunk = new RetrievedChunk();
        chunk.setDocumentCode("KB-001"); // only doc code is set
        
        List<Citation> citations = citationBuilder.buildCitations(Collections.singletonList(chunk));
        
        assertEquals(1, citations.size());
        Citation citation = citations.get(0);
        assertEquals("KB-001", citation.getDocumentCode());
        assertNull(citation.getTitle());
        assertNull(citation.getVersion());
        assertNull(citation.getPage());
        assertNull(citation.getSection());
    }

    @Test
    void buildCitations_doesNotModifyRetrievedChunk() {
        RetrievedChunk chunk = createChunk("KB-001", "Title A", "1.0", 1, "Sec-A");
        chunk.setContent("Original Content");
        
        citationBuilder.buildCitations(Collections.singletonList(chunk));
        
        assertEquals("Original Content", chunk.getContent());
    }

    private RetrievedChunk createChunk(String code, String title, String version, Integer page, String section) {
        RetrievedChunk chunk = new RetrievedChunk();
        chunk.setDocumentCode(code);
        chunk.setTitle(title);
        chunk.setVersion(version);
        chunk.setPage(page);
        chunk.setSection(section);
        chunk.setContent("Sample content");
        return chunk;
    }
}
