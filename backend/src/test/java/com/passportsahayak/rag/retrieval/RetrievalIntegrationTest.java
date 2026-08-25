package com.passportsahayak.rag.retrieval;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@EnabledIfSystemProperty(named = "integration.tests.enabled", matches = "true")
class RetrievalIntegrationTest {

    @Autowired
    private VectorStore vectorStore;

    @Autowired
    private RetrievalService retrievalService;

    @Test
    void testRealRetrievalPipeline() {
        // This test only runs if -Dintegration.tests.enabled=true is passed.
        // We first clear or add some known data to ensure predictable results,
        // but since we shouldn't necessarily wipe the DB, we can just insert a unique chunk.
        
        String uniqueContent = "INTEGRATION_TEST_CONTENT_" + System.currentTimeMillis();
        
        // Mock a Document with some metadata to insert
        Document doc = new Document(uniqueContent, Map.of(
                        "audience", "APPLICANT",
                        "documentCode", "INT-TEST-001"
                ));
                
        vectorStore.add(List.of(doc));
        
        try {
            // Retrieve
            List<RetrievedChunk> results = retrievalService.retrieve(uniqueContent, "APPLICANT", 5);
            
            assertNotNull(results);
            assertFalse(results.isEmpty(), "Should retrieve the document we just inserted");
            
            RetrievedChunk topMatch = results.get(0);
            assertEquals("APPLICANT", topMatch.getAudience());
            assertEquals("INT-TEST-001", topMatch.getDocumentCode());
            assertNotNull(topMatch.getSimilarityScore(), "Similarity score should be populated by real VectorStore");
            assertTrue(topMatch.getSimilarityScore() >= 0.5, "Threshold must be met");
            
            // Test Official filter block
            List<RetrievedChunk> offResults = retrievalService.retrieve(uniqueContent, "OFFICIAL", 5);
            assertTrue(offResults.stream().anyMatch(c -> "INT-TEST-001".equals(c.getDocumentCode())),
                    "Official should be able to see Applicant documents");
            
            // Note: In a real system, you might not want to rely on the newly inserted vector
            // being instantly searchable if there's indexing latency, but MariaDB is usually synchronous.
        } finally {
            // Cleanup - usually you'd delete the document, but vectorStore.delete() requires IDs.
            // Spring AI Document has an ID.
            vectorStore.delete(List.of(doc.getId()));
        }
    }
}
