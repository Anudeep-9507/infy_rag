package com.passportsahayak.rag.ingestion.chunking;

import com.passportsahayak.rag.ingestion.IngestionResult;
import com.passportsahayak.rag.ingestion.ParsedDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ChunkingTest {

    private ChunkingProperties properties;
    private TokenDocumentChunker chunker;
    private ChunkMetadataEnricher enricher;

    @BeforeEach
    void setUp() {
        properties = new ChunkingProperties();
        properties.setChunkSize(10); // very small chunk size
        properties.setMinChunkSizeChars(10); // allow small chunks
        chunker = new TokenDocumentChunker(properties);
        enricher = new ChunkMetadataEnricher();
    }

    @Test
    void shouldPreserveMetadataAndAssignChunkIndex() {
        // Arrange
        IngestionResult result = new IngestionResult();
        result.setDocumentCode("KB-TEST-001");
        result.setVersion("v1.0");
        result.setTitle("Test Title");
        result.setDocumentType("POLICY");
        result.setAudience("ALL");
        result.setClassification("PUBLIC");
        result.setEffectiveDate("2024-01-01");

        Map<Integer, String> pages = new HashMap<>();
        String page1Text = "This is a very long text that should be split into multiple chunks because the chunk size is set to a small value. We need to ensure that the split actually happens and the resulting chunks retain the proper metadata. The TokenTextSplitter should divide this text appropriately based on the token count.";
        pages.put(1, page1Text);
        pages.put(2, "Short text page 2");

        ParsedDocument parsedDoc = new ParsedDocument("test.pdf", "pdf", pages, page1Text + "\nShort text page 2");

        // Act
        List<Document> pageDocs = enricher.enrichAndCreateDocuments(parsedDoc, result);
        List<Document> splitChunks = chunker.chunk(pageDocs);
        List<Document> finalChunks = enricher.assignChunkIndices(splitChunks);

        // Assert
        assertThat(finalChunks).isNotEmpty();
        assertThat(finalChunks.size()).isGreaterThan(2); // Since page 1 should be split

        int page1ChunkCount = 0;
        int page2ChunkCount = 0;

        for (int i = 0; i < finalChunks.size(); i++) {
            Document chunk = finalChunks.get(i);
            Map<String, Object> metadata = chunk.getMetadata();

            // Verify all required metadata keys are present
            assertThat(metadata).containsKeys(
                    "documentCode", "title", "version", "docType", 
                    "audience", "classification", "effectiveDate", 
                    "page", "section", "chunkIndex"
            );

            // Verify values
            assertThat(metadata.get("documentCode")).isEqualTo("KB-TEST-001");
            assertThat(metadata.get("version")).isEqualTo("v1.0");
            assertThat(metadata.get("chunkIndex")).isEqualTo(i + 1); // 1-based index
            assertThat(metadata.get("section")).isEqualTo("UNKNOWN");

            // Verify page metadata preservation
            if (metadata.get("page").equals(1)) {
                page1ChunkCount++;
            } else if (metadata.get("page").equals(2)) {
                page2ChunkCount++;
            }
        }

        // Verify that page 1 resulted in multiple chunks and page 2 resulted in at least 1
        assertThat(page1ChunkCount).isGreaterThan(1);
        assertThat(page2ChunkCount).isGreaterThanOrEqualTo(1);
        assertThat(page1ChunkCount + page2ChunkCount).isEqualTo(finalChunks.size());
    }
}
