package com.passportsahayak.rag.ingestion.chunking;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TokenDocumentChunker implements DocumentChunker {

    private final ChunkingProperties properties;
    private final TokenTextSplitter splitter;

    @Autowired
    public TokenDocumentChunker(ChunkingProperties properties) {
        this.properties = properties;
        
        // Attempting to use the constructor that takes boolean keepSeparator at the end
        // Spring AI 1.1.8 typically provides this constructor in TokenTextSplitter.
        this.splitter = new TokenTextSplitter(
                properties.getChunkSize(),
                properties.getMinChunkSizeChars(),
                properties.getMinChunkLengthToEmbed(),
                properties.getMaxNumChunks(),
                properties.isKeepSeparator(),
                java.util.List.of('.', '?', '!', '\n')
        );
    }

    @Override
    public List<Document> chunk(List<Document> documents) {
        if (documents == null || documents.isEmpty()) {
            return List.of();
        }
        return splitter.apply(documents);
    }
}
