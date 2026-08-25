package com.passportsahayak.rag.citation;

import java.util.Objects;

public class Citation {
    private String documentCode;
    private String title;
    private String version;
    private Integer page;
    private String section;
    private String docType;
    private String effectiveDate;
    private Integer chunkIndex;

    public Citation() {}

    public String getDocumentCode() { return documentCode; }
    public void setDocumentCode(String documentCode) { this.documentCode = documentCode; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public Integer getPage() { return page; }
    public void setPage(Integer page) { this.page = page; }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public String getDocType() { return docType; }
    public void setDocType(String docType) { this.docType = docType; }

    public String getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(String effectiveDate) { this.effectiveDate = effectiveDate; }

    public Integer getChunkIndex() { return chunkIndex; }
    public void setChunkIndex(Integer chunkIndex) { this.chunkIndex = chunkIndex; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Citation citation = (Citation) o;
        return Objects.equals(documentCode, citation.documentCode) &&
               Objects.equals(title, citation.title) &&
               Objects.equals(version, citation.version) &&
               Objects.equals(page, citation.page) &&
               Objects.equals(section, citation.section) &&
               Objects.equals(docType, citation.docType) &&
               Objects.equals(effectiveDate, citation.effectiveDate) &&
               Objects.equals(chunkIndex, citation.chunkIndex);
    }

    @Override
    public int hashCode() {
        return Objects.hash(documentCode, title, version, page, section, docType, effectiveDate, chunkIndex);
    }
}
