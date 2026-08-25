package com.passportsahayak.rag.retrieval;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RetrievalService {

    private static final Logger logger = LoggerFactory.getLogger(RetrievalService.class);
    private final VectorStore vectorStore;
    private static final double SIMILARITY_THRESHOLD = 0.5;

    public RetrievalService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public List<RetrievedChunk> retrieve(List<String> queries, String audienceRole, int topK) {
        if (queries == null || queries.isEmpty()) {
            throw new RetrievalException("Queries cannot be null or empty");
        }

        long startTime = System.currentTimeMillis();
        int candidatePoolSize = Math.max(100, topK * 10);

        List<Document> allCandidates = new java.util.ArrayList<>();
        for (String q : queries) {
            SearchRequest request = SearchRequest.builder()
                    .query(q)
                    .topK(candidatePoolSize)
                    .similarityThreshold(SIMILARITY_THRESHOLD)
                    .build();
            allCandidates.addAll(vectorStore.similaritySearch(request));
        }

        int candidateCount = allCandidates.size();

        // Deduplicate based on document ID to ensure unique chunks, keeping the highest score
        Map<String, Document> uniqueDocs = new java.util.HashMap<>();
        for (Document doc : allCandidates) {
            uniqueDocs.merge(doc.getId(), doc, (existing, replacement) -> {
                Double existingScore = existing.getScore() != null ? existing.getScore() : -1.0;
                Double replacementScore = replacement.getScore() != null ? replacement.getScore() : -1.0;
                return replacementScore > existingScore ? replacement : existing;
            });
        }

        List<RetrievedChunk> finalResults = uniqueDocs.values().stream()
                .filter(this::passesThreshold)
                .filter(doc -> passesAudienceFilter(doc, audienceRole))
                .map(doc -> mapToRetrievedChunk(doc))
                .sorted(getDeterministicComparator())
                .limit(topK)
                .collect(Collectors.toList());
                
        long duration = System.currentTimeMillis() - startTime;
        
        long passingThreshold = uniqueDocs.values().stream().filter(this::passesThreshold).count();
        long passingAuth = uniqueDocs.values().stream().filter(this::passesThreshold).filter(doc -> passesAudienceFilter(doc, audienceRole)).count();

        logger.info("Retrieval metrics: candidate count={}, unique={}, passing threshold={}, passing auth={}, final count={}, duration={}ms",
                candidateCount, uniqueDocs.size(), passingThreshold, passingAuth, finalResults.size(), duration);

        return finalResults;
    }

    public List<RetrievedChunk> retrieve(String query, String audienceRole, int topK) {
        if (!StringUtils.hasText(query)) {
            throw new RetrievalException("Query cannot be null or blank");
        }
        return retrieve(List.of(query), audienceRole, topK);
    }

    private boolean passesThreshold(Document document) {
        return document.getScore() != null && document.getScore() >= SIMILARITY_THRESHOLD;
    }

    private boolean passesAudienceFilter(Document document, String audienceRole) {
        if (audienceRole == null) {
            return false;
        }

        String docAudience = getString(document.getMetadata(), "audience");
        if (docAudience == null || "UNKNOWN".equalsIgnoreCase(docAudience)) {
            return false;
        }
        
        docAudience = docAudience.toUpperCase();
        String userRole = audienceRole.toUpperCase();

        if (userRole.equals("ADMIN")) {
            return true;
        }

        if (userRole.equals("OFFICIAL")) {
            return docAudience.equals("APPLICANT") || docAudience.equals("OFFICIAL");
        }

        if (userRole.equals("APPLICANT")) {
            return docAudience.equals("APPLICANT");
        }

        return false;
    }

    private RetrievedChunk mapToRetrievedChunk(Document document) {
        RetrievedChunk chunk = new RetrievedChunk();
        chunk.setContent(document.getText());
        chunk.setSimilarityScore(document.getScore());
        
        Map<String, Object> metadata = document.getMetadata();
        chunk.setDocumentCode(getString(metadata, "documentCode"));
        chunk.setTitle(getString(metadata, "title"));
        chunk.setVersion(getString(metadata, "version"));
        chunk.setDocType(getString(metadata, "docType"));
        chunk.setAudience(getString(metadata, "audience"));
        chunk.setClassification(getString(metadata, "classification"));
        chunk.setEffectiveDate(getString(metadata, "effectiveDate"));
        chunk.setPage(getInteger(metadata, "page"));
        chunk.setSection(getString(metadata, "section"));
        chunk.setChunkIndex(getInteger(metadata, "chunkIndex"));
        
        return chunk;
    }

    private String getString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : null;
    }

    private Integer getInteger(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val instanceof Integer) {
            return (Integer) val;
        } else if (val instanceof Number) {
            return ((Number) val).intValue();
        } else if (val instanceof String) {
            try {
                return Integer.parseInt((String) val);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private Comparator<RetrievedChunk> getDeterministicComparator() {
        return Comparator.comparing(RetrievedChunk::getSimilarityScore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(RetrievedChunk::getDocumentCode, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(RetrievedChunk::getVersion, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(RetrievedChunk::getPage, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(RetrievedChunk::getChunkIndex, Comparator.nullsLast(Comparator.naturalOrder()));
    }
}
