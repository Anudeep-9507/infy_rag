package com.passportsahayak.rag.prompt;

import com.passportsahayak.rag.retrieval.RetrievedChunk;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class ContextBuilder {

    public RagContext buildContext(List<RetrievedChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return new RagContext("", Collections.emptyList(), true);
        }

        StringBuilder contextBuilder = new StringBuilder();
        List<RetrievedChunk> chunksUsed = new ArrayList<>(chunks.size());

        for (int i = 0; i < chunks.size(); i++) {
            RetrievedChunk chunk = chunks.get(i);
            chunksUsed.add(chunk);

            contextBuilder.append("--- SOURCE ").append(i + 1).append(" ---\n");
            contextBuilder.append("Document Code: ").append(getOrDefault(chunk.getDocumentCode())).append("\n");
            contextBuilder.append("Title: ").append(getOrDefault(chunk.getTitle())).append("\n");
            contextBuilder.append("Version: ").append(getOrDefault(chunk.getVersion())).append("\n");
            contextBuilder.append("Document Type: ").append(getOrDefault(chunk.getDocType())).append("\n");
            contextBuilder.append("Audience: ").append(getOrDefault(chunk.getAudience())).append("\n");
            contextBuilder.append("Classification: ").append(getOrDefault(chunk.getClassification())).append("\n");
            contextBuilder.append("Effective Date: ").append(getOrDefault(chunk.getEffectiveDate())).append("\n");
            
            contextBuilder.append("Page: ").append(chunk.getPage() != null ? chunk.getPage().toString() : "N/A").append("\n");
            contextBuilder.append("Section: ").append(getOrDefault(chunk.getSection())).append("\n");
            contextBuilder.append("Chunk Index: ").append(chunk.getChunkIndex() != null ? chunk.getChunkIndex().toString() : "N/A").append("\n");
            contextBuilder.append("\nContent:\n");
            contextBuilder.append(getOrDefault(chunk.getContent())).append("\n\n");
        }

        return new RagContext(contextBuilder.toString().trim(), chunksUsed, false);
    }

    private String getOrDefault(String value) {
        return (value != null && !value.trim().isEmpty()) ? value : "N/A";
    }
}
