package com.passportsahayak.rag.ingestion;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class PdfDocumentParser implements DocumentParser {

    @Override
    public ParsedDocument parse(MultipartFile file) throws DocumentParsingException {
        try {
            Resource resource = new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };
            
            PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(resource, PdfDocumentReaderConfig.builder().build());
            List<Document> documents = pdfReader.get();
            
            if (documents == null || documents.isEmpty()) {
                throw new DocumentParsingException("Parsed PDF resulted in 0 pages.");
            }

            Map<Integer, String> pages = new HashMap<>();
            StringBuilder rawTextBuilder = new StringBuilder();

            int defaultPageNumber = 1;
            for (Document doc : documents) {
                String content = cleanText(doc.getText());
                
                int pageNum = defaultPageNumber;
                if (doc.getMetadata().containsKey("page_number")) {
                    Object val = doc.getMetadata().get("page_number");
                    if (val instanceof Integer) {
                        pageNum = (Integer) val;
                    } else if (val instanceof String) {
                        try {
                            pageNum = Integer.parseInt((String) val);
                        } catch (NumberFormatException ignored) {}
                    }
                }
                
                pages.put(pageNum, content);
                rawTextBuilder.append(content).append("\n\n");
                defaultPageNumber++;
            }

            return new ParsedDocument(file.getOriginalFilename(), "pdf", pages, rawTextBuilder.toString());

        } catch (IOException e) {
            throw new DocumentParsingException("Failed to read PDF file: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new DocumentParsingException("Error parsing PDF document: " + e.getMessage(), e);
        }
    }
    
    private String cleanText(String text) {
        if (text == null) return "";
        // Normalize line endings
        text = text.replaceAll("\\r\\n", "\n").replaceAll("\\r", "\n");
        // Remove excessive whitespace but preserve newlines
        text = text.replaceAll("(?m)^\\s+$", ""); // remove whitespace-only lines
        return text.trim();
    }
}
