package com.passportsahayak.rag.ingestion;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "ENABLE_MARIADB_INTEGRATION_TESTS", matches = "true")
public class MariaDbVectorStoreIntegrationTest {

    @Autowired
    private VectorStore vectorStore;

    @Autowired
    private VectorStoreService vectorStoreService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void testVectorStorePersistence() {
        // Given
        String documentCode = "KB-TEST-001";
        String version = "v1.0";
        Map<String, Object> metadata = Map.of(
                "documentCode", documentCode,
                "version", version,
                "title", "Integration Test Title",
                "docType", "TEST",
                "audience", "ADMIN",
                "classification", "PUBLIC",
                "page", "1",
                "chunkIndex", "1"
        );
        Document document = new Document("This is a test chunk for MariaDB VectorStore.", metadata);

        // When
        int stored = vectorStoreService.persist(List.of(document));

        // Then
        assertThat(stored).isEqualTo(1);

        // Verify the database table exists and contains the record
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vector_store WHERE JSON_VALUE(metadata, '$.documentCode') = ?", 
                Integer.class, 
                documentCode
        );
        
        assertThat(count).isNotNull().isEqualTo(1);

        // Verify the embedding dimension is 1536 (if the column exists and DB supports it)
        // We verify just that the embedding is not null here. Spring AI MariaDB handles VECTOR type.
        Integer hasEmbedding = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vector_store WHERE embedding IS NOT NULL AND JSON_VALUE(metadata, '$.documentCode') = ?", 
                Integer.class, 
                documentCode
        );
        
        assertThat(hasEmbedding).isNotNull().isEqualTo(1);
    }
}
