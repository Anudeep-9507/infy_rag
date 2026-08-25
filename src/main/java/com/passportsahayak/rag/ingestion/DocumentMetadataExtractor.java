package com.passportsahayak.rag.ingestion;

import org.springframework.stereotype.Component;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class DocumentMetadataExtractor {

    // Document Code: KB-PASS-001
    private static final Pattern CODE_PATTERN = Pattern.compile("Document Code:\\s*(KB-[\\w-]+)", Pattern.CASE_INSENSITIVE);
    
    // Version: v1.0
    private static final Pattern VERSION_PATTERN = Pattern.compile("Version:\\s*(v[\\d\\.]+)", Pattern.CASE_INSENSITIVE);
    
    // Title: Passport Types & Eligibility
    private static final Pattern TITLE_PATTERN = Pattern.compile("Title:\\s*([^\\n]+)", Pattern.CASE_INSENSITIVE);
    
    // Document Type: POLICY
    private static final Pattern TYPE_PATTERN = Pattern.compile("Document Type:\\s*(\\w+)", Pattern.CASE_INSENSITIVE);
    
    // Audience: APPLICANT
    private static final Pattern AUDIENCE_PATTERN = Pattern.compile("Audience:\\s*(\\w+)", Pattern.CASE_INSENSITIVE);
    
    // Classification: PUBLIC
    private static final Pattern CLASSIFICATION_PATTERN = Pattern.compile("Classification:\\s*(\\w+)", Pattern.CASE_INSENSITIVE);
    
    // Effective Date: 2024-01-01
    private static final Pattern DATE_PATTERN = Pattern.compile("Effective Date:\\s*([\\d-]+)", Pattern.CASE_INSENSITIVE);

    public void extractAndApplyMetadata(ParsedDocument parsedDoc, IngestionResult result) {
        String text = parsedDoc.getRawText();
        if (text == null) return;
        
        // Use the first 2000 characters to search for metadata to avoid searching entire document
        String searchArea = text.length() > 2000 ? text.substring(0, 2000) : text;
        
        result.setDocumentCode(extractValue(CODE_PATTERN, searchArea, "Document Code", result));
        result.setVersion(extractValue(VERSION_PATTERN, searchArea, "Version", result));
        result.setTitle(extractValue(TITLE_PATTERN, searchArea, "Title", result));
        result.setDocumentType(extractValue(TYPE_PATTERN, searchArea, "Document Type", result));
        result.setAudience(extractValue(AUDIENCE_PATTERN, searchArea, "Audience", result));
        result.setClassification(extractValue(CLASSIFICATION_PATTERN, searchArea, "Classification", result));
        result.setEffectiveDate(extractValue(DATE_PATTERN, searchArea, "Effective Date", result));
    }

    private String extractValue(Pattern pattern, String text, String fieldName, IngestionResult result) {
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        
        if (result.getWarnings() != null) {
            result.getWarnings().add("Missing optional metadata: " + fieldName);
        }
        return null;
    }
}
