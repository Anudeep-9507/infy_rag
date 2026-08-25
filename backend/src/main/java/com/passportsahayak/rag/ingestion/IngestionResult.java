package com.passportsahayak.rag.ingestion;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class IngestionResult {

    private UUID documentId;
    private String documentCode;
    private String title;
    private String version;
    private String fileName;
    private String documentType;
    private String audience;
    private String classification;
    private String effectiveDate;
    private String status;
    private int pagesExtracted;
    private int charactersExtracted;
    private int chunksCreated;
    private int vectorsStored;
    private long extractionTimeMs;
    private List<String> warnings;

    // Getters and Setters

    @JsonProperty("documentId")
    public UUID getDocumentId() { return documentId; }
    public void setDocumentId(UUID documentId) { this.documentId = documentId; }

    @JsonIgnore
    public String getDocumentCode() { return documentCode; }
    public void setDocumentCode(String documentCode) { this.documentCode = documentCode; }

    @JsonIgnore
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    @JsonIgnore
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    @JsonIgnore
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    @JsonIgnore
    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }

    @JsonIgnore
    public String getAudience() { return audience; }
    public void setAudience(String audience) { this.audience = audience; }

    @JsonIgnore
    public String getClassification() { return classification; }
    public void setClassification(String classification) { this.classification = classification; }

    @JsonIgnore
    public String getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(String effectiveDate) { this.effectiveDate = effectiveDate; }

    @JsonIgnore
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @JsonIgnore
    public int getPagesExtracted() { return pagesExtracted; }
    public void setPagesExtracted(int pagesExtracted) { this.pagesExtracted = pagesExtracted; }

    @JsonIgnore
    public int getCharactersExtracted() { return charactersExtracted; }
    public void setCharactersExtracted(int charactersExtracted) { this.charactersExtracted = charactersExtracted; }

    @JsonIgnore
    public long getExtractionTimeMs() { return extractionTimeMs; }
    public void setExtractionTimeMs(long extractionTimeMs) { this.extractionTimeMs = extractionTimeMs; }

    @JsonIgnore
    public List<String> getWarnings() { return warnings; }
    public void setWarnings(List<String> warnings) { this.warnings = warnings; }

    @JsonProperty("chunks_created")
    public int getChunksCreated() { return chunksCreated; }
    public void setChunksCreated(int chunksCreated) { this.chunksCreated = chunksCreated; }

    @JsonIgnore
    public int getVectorsStored() { return vectorsStored; }
    public void setVectorsStored(int vectorsStored) { this.vectorsStored = vectorsStored; }
    
    @JsonProperty("ingestion_time_ms")
    public long getIngestionTimeMs() { return extractionTimeMs; }
    
    @JsonProperty("metadata")
    public Map<String, String> getMetadata() {
        Map<String, String> meta = new HashMap<>();
        if (documentCode != null) meta.put("documentCode", documentCode);
        if (title != null) meta.put("title", title);
        if (version != null) meta.put("version", version);
        if (documentType != null) meta.put("documentType", documentType);
        if (audience != null) meta.put("audience", audience);
        if (classification != null) meta.put("classification", classification);
        if (effectiveDate != null) meta.put("effectiveDate", effectiveDate);
        return meta;
    }
}
