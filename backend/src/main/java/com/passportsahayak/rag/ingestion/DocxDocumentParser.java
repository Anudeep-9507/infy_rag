package com.passportsahayak.rag.ingestion;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DocxDocumentParser implements DocumentParser {

    @Override
    public ParsedDocument parse(MultipartFile file) throws DocumentParsingException {
        try {
            Resource resource = new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };
            
            TikaDocumentReader tikaReader = new TikaDocumentReader(resource);
            List<Document> documents = tikaReader.get();
            
            if (documents == null || documents.isEmpty()) {
                throw new DocumentParsingException("Parsed DOCX resulted in empty content.");
            }

            Map<Integer, String> pages = new HashMap<>();
            StringBuilder rawTextBuilder = new StringBuilder();

            // Tika might not chunk by physical pages for DOCX reliably, 
            // but we map each returned Document to an incrementing chunk/page index
            int index = 1;
            for (Document doc : documents) {
                String content = cleanText(doc.getText());
                
                int pageNum = index;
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
                index++;
            }

            return new ParsedDocument(file.getOriginalFilename(), "docx", pages, rawTextBuilder.toString());

        } catch (IOException e) {
            throw new DocumentParsingException("Failed to read DOCX file: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new DocumentParsingException("Error parsing DOCX document: " + e.getMessage(), e);
        }
    }
    
    private String cleanText(String text) {
        if (text == null) return "";
        text = text.replaceAll("\\r\\n", "\n").replaceAll("\\r", "\n");
        text = text.replaceAll("(?m)^\\s+$", "");
        return text.trim();
    }
}
