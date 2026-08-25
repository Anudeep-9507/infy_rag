package com.passportsahayak.rag.retrieval;

import java.util.Objects;

public class RetrievedChunk {
    private String content;
    private Double similarityScore;
    private String documentCode;
    private String title;
    private String version;
    private String docType;
    private String audience;
    private String classification;
    private String effectiveDate;
    private Integer page;
    private String section;
    private Integer chunkIndex;

    public RetrievedChunk() {}

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    
    public Double getSimilarityScore() { return similarityScore; }
    public void setSimilarityScore(Double similarityScore) { this.similarityScore = similarityScore; }
    
    public String getDocumentCode() { return documentCode; }
    public void setDocumentCode(String documentCode) { this.documentCode = documentCode; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    
    public String getDocType() { return docType; }
    public void setDocType(String docType) { this.docType = docType; }
    
    public String getAudience() { return audience; }
    public void setAudience(String audience) { this.audience = audience; }
    
    public String getClassification() { return classification; }
    public void setClassification(String classification) { this.classification = classification; }
    
    public String getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(String effectiveDate) { this.effectiveDate = effectiveDate; }
    
    public Integer getPage() { return page; }
    public void setPage(Integer page) { this.page = page; }
    
    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    
    public Integer getChunkIndex() { return chunkIndex; }
    public void setChunkIndex(Integer chunkIndex) { this.chunkIndex = chunkIndex; }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RetrievedChunk that = (RetrievedChunk) o;
        return Objects.equals(content, that.content) &&
                Objects.equals(similarityScore, that.similarityScore) &&
                Objects.equals(documentCode, that.documentCode) &&
                Objects.equals(title, that.title) &&
                Objects.equals(version, that.version) &&
                Objects.equals(docType, that.docType) &&
                Objects.equals(audience, that.audience) &&
                Objects.equals(classification, that.classification) &&
                Objects.equals(effectiveDate, that.effectiveDate) &&
                Objects.equals(page, that.page) &&
                Objects.equals(section, that.section) &&
                Objects.equals(chunkIndex, that.chunkIndex);
    }

    @Override
    public int hashCode() {
        return Objects.hash(content, similarityScore, documentCode, title, version, docType, audience, classification, effectiveDate, page, section, chunkIndex);
    }
}
