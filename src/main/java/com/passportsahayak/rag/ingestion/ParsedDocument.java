package com.passportsahayak.rag.ingestion;

import java.util.Map;

public class ParsedDocument {
    private String fileName;
    private String fileType;
    
    // Page number -> Page content
    private Map<Integer, String> pages;
    
    // Extracted raw text without page separation
    private String rawText;

    public ParsedDocument(String fileName, String fileType, Map<Integer, String> pages, String rawText) {
        this.fileName = fileName;
        this.fileType = fileType;
        this.pages = pages;
        this.rawText = rawText;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFileType() {
        return fileType;
    }

    public Map<Integer, String> getPages() {
        return pages;
    }

    public String getRawText() {
        return rawText;
    }
}
