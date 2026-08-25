package com.passportsahayak.rag.retrieval;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RetrievalServiceTest {

    @Mock
    private VectorStore vectorStore;

    private RetrievalService retrievalService;

    @BeforeEach
    void setUp() {
        retrievalService = new RetrievalService(vectorStore);
    }

    @Test
    void testNullOrBlankQueryRejected() {
        assertThrows(RetrievalException.class, () -> retrievalService.retrieve((String) null, "APPLICANT", 5));
        assertThrows(RetrievalException.class, () -> retrievalService.retrieve("   ", "APPLICANT", 5));
        assertThrows(RetrievalException.class, () -> retrievalService.retrieve("", "APPLICANT", 5));
    }

    @Test
    void testSimilarityThresholds() {
        Document doc1 = createDocument("doc1", 0.49, "APPLICANT");
        Document doc2 = createDocument("doc2", 0.4999, "APPLICANT");
        Document doc3 = createDocument("doc3", 0.50, "APPLICANT");
        Document doc4 = createDocument("doc4", 0.5000, "APPLICANT");
        Document doc5 = createDocument("doc5", 0.51, "APPLICANT");

        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(Arrays.asList(doc1, doc2, doc3, doc4, doc5));

        List<RetrievedChunk> results = retrievalService.retrieve("query", "APPLICANT", 10);

        assertEquals(3, results.size(), "Only scores >= 0.5 should pass");
        assertTrue(results.stream().anyMatch(c -> c.getSimilarityScore().equals(0.50)));
        assertTrue(results.stream().anyMatch(c -> c.getSimilarityScore().equals(0.5000)));
        assertTrue(results.stream().anyMatch(c -> c.getSimilarityScore().equals(0.51)));
    }

    @Test
    void testApplicantAudienceFiltering() {
        // Applicant + Applicant chunk -> accepted
        // Applicant + Official chunk -> rejected
        Document appChunk = createDocument("app1", 0.8, "APPLICANT");
        Document offChunk = createDocument("off1", 0.9, "OFFICIAL");
        
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(Arrays.asList(appChunk, offChunk));

        List<RetrievedChunk> results = retrievalService.retrieve("query", "APPLICANT", 5);
        
        assertEquals(1, results.size());
        assertEquals("app1", results.get(0).getContent());
    }
    
    @Test
    void testOfficialAudienceFiltering() {
        // Official + Applicant chunk -> accepted
        // Official + Official chunk -> accepted
        Document appChunk = createDocument("app1", 0.8, "APPLICANT");
        Document offChunk = createDocument("off1", 0.9, "OFFICIAL");
        
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(Arrays.asList(appChunk, offChunk));

        List<RetrievedChunk> results = retrievalService.retrieve("query", "OFFICIAL", 5);
        
        assertEquals(2, results.size());
    }

    @Test
    void testAdminAudienceFiltering() {
        // Admin + Applicant -> accepted
        // Admin + Official -> accepted
        // Admin + UNKNOWN -> rejected (UNKNOWN never grants access)
        Document appChunk = createDocument("app1", 0.8, "APPLICANT");
        Document offChunk = createDocument("off1", 0.9, "OFFICIAL");
        Document unkChunk = createDocument("unk1", 0.9, "UNKNOWN");
        
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(Arrays.asList(appChunk, offChunk, unkChunk));

        List<RetrievedChunk> results = retrievalService.retrieve("query", "ADMIN", 5);
        
        assertEquals(2, results.size());
        assertFalse(results.stream().anyMatch(c -> "UNKNOWN".equals(c.getAudience())));
    }

    @Test
    void testUnknownRoleDoesNotGrantAccess() {
        Document appChunk = createDocument("app1", 0.8, "APPLICANT");
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(Collections.singletonList(appChunk));

        List<RetrievedChunk> results = retrievalService.retrieve("query", "UNKNOWN", 5);
        assertEquals(0, results.size());
    }

    @Test
    void testTopKAppliedAfterFiltering() {
        Document off1 = createDocument("off1", 0.99, "OFFICIAL");
        Document off2 = createDocument("off2", 0.98, "OFFICIAL");
        Document app1 = createDocument("app1", 0.97, "APPLICANT");
        Document app2 = createDocument("app2", 0.96, "APPLICANT");
        Document app3 = createDocument("app3", 0.95, "APPLICANT");
        Document app4 = createDocument("app4", 0.94, "APPLICANT");

        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(Arrays.asList(off1, off2, app1, app2, app3, app4));

        // Request topK = 3 for APPLICANT
        List<RetrievedChunk> results = retrievalService.retrieve("query", "APPLICANT", 3);
        
        assertEquals(3, results.size());
        assertEquals(0.97, results.get(0).getSimilarityScore());
        assertEquals(0.96, results.get(1).getSimilarityScore());
        assertEquals(0.95, results.get(2).getSimilarityScore());
    }

    @Test
    void testDeterministicOrdering() {
        Document doc1 = createDocument("d1", 0.8, "APPLICANT", "DOC_A", "1.0", 1, 1);
        Document doc2 = createDocument("d2", 0.8, "APPLICANT", "DOC_A", "1.0", 1, 2);
        Document doc3 = createDocument("d3", 0.8, "APPLICANT", "DOC_B", "1.0", 1, 1);
        Document doc4 = createDocument("d4", 0.85, "APPLICANT", "DOC_C", "1.0", 1, 1);

        // Input out of order
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(Arrays.asList(doc1, doc3, doc2, doc4));

        List<RetrievedChunk> results = retrievalService.retrieve("query", "APPLICANT", 10);
        
        assertEquals(4, results.size());
        assertEquals("d4", results.get(0).getContent()); // score 0.85
        assertEquals("d1", results.get(1).getContent()); // score 0.8, DOC_A, chunk 1
        assertEquals("d2", results.get(2).getContent()); // score 0.8, DOC_A, chunk 2
        assertEquals("d3", results.get(3).getContent()); // score 0.8, DOC_B
    }

    @Test
    void testSecurityRegression() {
        // OFFICIAL chunk similarity=0.95
        Document offChunk = createDocument("offContent", 0.95, "OFFICIAL");
        // APPLICANT chunk similarity=0.51
        Document appChunk = createDocument("appContent", 0.51, "APPLICANT");

        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(Arrays.asList(offChunk, appChunk));

        List<RetrievedChunk> results = retrievalService.retrieve("query", "APPLICANT", 10);
        
        assertEquals(1, results.size());
        assertEquals("appContent", results.get(0).getContent());
        assertEquals(0.51, results.get(0).getSimilarityScore());
    }

    @Test
    void testVectorStoreException() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenThrow(new RuntimeException("DB down"));

        assertThrows(RuntimeException.class, () -> retrievalService.retrieve("query", "APPLICANT", 5));
    }

    @Test
    void testMetadataMappingAndScoreSemantics() {
        Map<String, Object> metadata = Map.of(
            "documentCode", "PPT-001",
            "title", "Passport Basics",
            "version", "v2",
            "docType", "MANUAL",
            "audience", "APPLICANT",
            "classification", "PUBLIC",
            "effectiveDate", "2026-01-01",
            "page", 42,
            "section", "3.1",
            "chunkIndex", 5
        );
        // Using Spring AI 1.1.8 explicit score via Document constructor or builder if available,
        // but here we can just create it. Spring AI 1.1.8 Document doesn't easily set score in constructor,
        // it requires an explicit score in the newer Builder or setting it. We mock it or use internal mapping.
        // Actually we can create a Document and see. Spring AI 1.x `Document` constructor doesn't take score.
        // We use Builder if available, but since we mock it, we just create standard Document, 
        // wait, earlier I verified `getScore()` exists. In tests I will mock it or pass it.
        
        Document mockDoc = org.mockito.Mockito.mock(Document.class);
        org.mockito.Mockito.lenient().when(mockDoc.getText()).thenReturn("test metadata mapping");
        org.mockito.Mockito.lenient().when(mockDoc.getMetadata()).thenReturn(metadata);
        org.mockito.Mockito.lenient().when(mockDoc.getScore()).thenReturn(0.99);
        org.mockito.Mockito.lenient().when(mockDoc.getId()).thenReturn(java.util.UUID.randomUUID().toString());
        Document doc = mockDoc;

        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(Collections.singletonList(doc));

        List<RetrievedChunk> results = retrievalService.retrieve("test query", "APPLICANT", 5);
        
        assertEquals(1, results.size());
        RetrievedChunk chunk = results.get(0);
        assertEquals("test metadata mapping", chunk.getContent());
        assertEquals(0.99, chunk.getSimilarityScore());
        assertEquals("PPT-001", chunk.getDocumentCode());
        assertEquals("Passport Basics", chunk.getTitle());
        assertEquals("v2", chunk.getVersion());
        assertEquals("MANUAL", chunk.getDocType());
        assertEquals("APPLICANT", chunk.getAudience());
        assertEquals("PUBLIC", chunk.getClassification());
        assertEquals("2026-01-01", chunk.getEffectiveDate());
        assertEquals(42, chunk.getPage());
        assertEquals("3.1", chunk.getSection());
        assertEquals(5, chunk.getChunkIndex());
    }

    private Document createDocument(String content, double score, String audience) {
        return createDocument(content, score, audience, null, null, null, null);
    }

    private Document createDocument(String content, double score, String audience, 
                                    String docCode, String version, Integer page, Integer chunkIndex) {
        Document mockDoc = org.mockito.Mockito.mock(Document.class);
        org.mockito.Mockito.lenient().when(mockDoc.getText()).thenReturn(content);
        org.mockito.Mockito.lenient().when(mockDoc.getScore()).thenReturn(score);
        org.mockito.Mockito.lenient().when(mockDoc.getId()).thenReturn(java.util.UUID.randomUUID().toString());
        
        Map<String, Object> metadata = new java.util.HashMap<>();
        if (audience != null) metadata.put("audience", audience);
        if (docCode != null) metadata.put("documentCode", docCode);
        if (version != null) metadata.put("version", version);
        if (page != null) metadata.put("page", page);
        if (chunkIndex != null) metadata.put("chunkIndex", chunkIndex);
        
        org.mockito.Mockito.lenient().when(mockDoc.getMetadata()).thenReturn(metadata);
        return mockDoc;
    }
}
