package com.passportsahayak.rag.ingestion.chunking;

import com.passportsahayak.rag.ingestion.IngestionResult;
import com.passportsahayak.rag.ingestion.ParsedDocument;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ChunkMetadataEnricher {

    public List<Document> enrichAndCreateDocuments(ParsedDocument parsedDoc, IngestionResult result) {
        List<Document> documents = new ArrayList<>();

        if (parsedDoc.getPages() == null || parsedDoc.getPages().isEmpty()) {
            return documents;
        }

        // Base metadata to apply to all pages/chunks
        Map<String, Object> baseMetadata = new HashMap<>();
        putIfNotNull(baseMetadata, "documentCode", result.getDocumentCode());
        putIfNotNull(baseMetadata, "title", result.getTitle());
        putIfNotNull(baseMetadata, "version", result.getVersion());
        putIfNotNull(baseMetadata, "docType", result.getDocumentType());
        putIfNotNull(baseMetadata, "audience", result.getAudience());
        putIfNotNull(baseMetadata, "classification", result.getClassification());
        putIfNotNull(baseMetadata, "effectiveDate", result.getEffectiveDate());
        
        // Section is currently null/unknown as per requirements
        baseMetadata.put("section", "UNKNOWN");

        for (Map.Entry<Integer, String> entry : parsedDoc.getPages().entrySet()) {
            Integer pageNum = entry.getKey();
            String pageContent = entry.getValue();

            if (pageContent != null && !pageContent.trim().isEmpty()) {
                Map<String, Object> pageMetadata = new HashMap<>(baseMetadata);
                // The canonical metadata key for the chunk must be: page
                pageMetadata.put("page", pageNum);
                
                Document doc = new Document(pageContent, pageMetadata);
                documents.add(doc);
            }
        }

        return documents;
    }

    public List<Document> assignChunkIndices(List<Document> chunks) {
        if (chunks == null) {
            return List.of();
        }

        List<Document> finalizedChunks = new ArrayList<>(chunks.size());
        int chunkIndex = 1; // 1-based chunkIndex convention

        for (Document chunk : chunks) {
            // Re-create the document to ensure the metadata map is mutable and properly copied
            Map<String, Object> newMetadata = new HashMap<>(chunk.getMetadata());
            newMetadata.put("chunkIndex", chunkIndex);
            
            Document finalDoc = new Document(chunk.getText(), newMetadata);
            finalizedChunks.add(finalDoc);
            
            chunkIndex++;
        }

        return finalizedChunks;
    }

    private void putIfNotNull(Map<String, Object> map, String key, Object value) {
        // Values may be null/unknown only where the source genuinely does not provide the information.
        // Spring AI Document does not allow null values in metadata map.
        // We will store "UNKNOWN" if value is null to ensure the key is present.
        map.put(key, value != null ? value : "UNKNOWN");
    }
}
