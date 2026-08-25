package com.passportsahayak.rag.embedding;

import com.passportsahayak.rag.ingestion.chunking.DocumentChunker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.apache.tika.Tika;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@EnabledIfSystemProperty(named = "azure.integration", matches = "true")
class AzureEmbeddingIntegrationTest {

    @Autowired
    private EmbeddingService embeddingService;

    @Autowired
    private DocumentChunker documentChunker;

    @Test
    void testRealEmbeddingWithActualKbChunk() throws Exception {
        // Read a real KB document
        File kbFile = new File("KnowledgeBase/passport_fee.txt");
        assertTrue(kbFile.exists(), "KB file must exist");
        
        String content = Files.readString(kbFile.toPath());
        
        Document doc = new Document(content, Map.of(
                "documentCode", "PFEE-001",
                "title", "Passport Fee Structure",
                "version", "1.0",
                "page", "1"
        ));
        
        // Chunk the document using the real chunker
        List<Document> chunks = documentChunker.chunk(List.of(doc));
        assertFalse(chunks.isEmpty());
        
        // Take just one chunk to avoid unnecessary costs
        Document singleChunk = chunks.get(0);
        
        // Call the real Azure Embedding Service
        List<EmbeddingResult> results = embeddingService.embed(List.of(singleChunk));
        
        // Assert results
        assertEquals(1, results.size());
        
        EmbeddingResult result = results.get(0);
        
        // Validate Dimension
        assertEquals(1536, result.embedding().size(), "Dimension must be 1536");
        
        // Validate Metadata Preservation
        assertEquals("PFEE-001", result.documentCode());
        assertEquals("1.0", result.version());
        assertNotNull(result.chunkIndex());
        assertEquals("1", result.page());
        
        System.out.println("Live Azure Embedding Test passed successfully.");
        System.out.println("Generated vector size: " + result.embedding().size());
    }
}
