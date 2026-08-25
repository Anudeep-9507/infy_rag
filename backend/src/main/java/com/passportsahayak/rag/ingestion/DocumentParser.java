package com.passportsahayak.rag.ingestion;

import org.springframework.web.multipart.MultipartFile;

public interface DocumentParser {

    /**
     * Parses the given document file and extracts text and structure.
     *
     * @param file the multipart file to parse
     * @return a ParsedDocument containing the extracted content
     * @throws DocumentParsingException if extraction fails
     */
    ParsedDocument parse(MultipartFile file) throws DocumentParsingException;
}
