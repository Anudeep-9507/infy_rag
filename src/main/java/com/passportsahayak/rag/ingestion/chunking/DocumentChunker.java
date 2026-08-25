package com.passportsahayak.rag.ingestion.chunking;

import org.springframework.ai.document.Document;

import java.util.List;

public interface DocumentChunker {
    List<Document> chunk(List<Document> documents);
}
