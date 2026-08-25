package com.passportsahayak.rag.prompt;

import com.passportsahayak.rag.retrieval.RetrievedChunk;
import java.util.Collections;
import java.util.List;

public class RagContext {

    private final String contextText;
    private final List<RetrievedChunk> chunksUsed;
    private final boolean empty;

    public RagContext(String contextText, List<RetrievedChunk> chunksUsed, boolean empty) {
        this.contextText = contextText;
        this.chunksUsed = chunksUsed != null ? Collections.unmodifiableList(chunksUsed) : Collections.emptyList();
        this.empty = empty;
    }

    public String getContextText() {
        return contextText;
    }

    public List<RetrievedChunk> getChunksUsed() {
        return chunksUsed;
    }

    public boolean isEmpty() {
        return empty;
    }
}
