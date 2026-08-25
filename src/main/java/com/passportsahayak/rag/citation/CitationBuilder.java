package com.passportsahayak.rag.citation;

import com.passportsahayak.rag.retrieval.RetrievedChunk;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class CitationBuilder {

    /**
     * Builds a list of Citation objects from RetrievedChunk objects.
     * Deduplicates based on documentCode, version, page, and section.
     * Preserves the first-seen order.
     */
    public List<Citation> buildCitations(List<RetrievedChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, Citation> citationMap = new LinkedHashMap<>();

        for (RetrievedChunk chunk : chunks) {
            String key = generateKey(chunk);
            if (!citationMap.containsKey(key)) {
                Citation citation = new Citation();
                citation.setDocumentCode(chunk.getDocumentCode());
                citation.setTitle(chunk.getTitle());
                citation.setVersion(chunk.getVersion());
                citation.setPage(chunk.getPage());
                citation.setSection(chunk.getSection());
                citation.setDocType(chunk.getDocType());
                citation.setEffectiveDate(chunk.getEffectiveDate());
                citation.setChunkIndex(chunk.getChunkIndex());
                
                citationMap.put(key, citation);
            }
        }

        return new ArrayList<>(citationMap.values());
    }

    private String generateKey(RetrievedChunk chunk) {
        return String.format("%s|%s|%s|%s",
                chunk.getDocumentCode() != null ? chunk.getDocumentCode() : "",
                chunk.getVersion() != null ? chunk.getVersion() : "",
                chunk.getPage() != null ? chunk.getPage() : "",
                chunk.getSection() != null ? chunk.getSection() : "");
    }
}
