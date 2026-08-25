package com.passportsahayak.rag.prompt;

/**
 * DTO representing the constructed RAG prompt for the LLM.
 */
public class RagPrompt {

    private final String systemPrompt;
    private final String userPrompt;
    private final boolean empty;

    public RagPrompt(String systemPrompt, String userPrompt, boolean empty) {
        this.systemPrompt = systemPrompt;
        this.userPrompt = userPrompt;
        this.empty = empty;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public String getUserPrompt() {
        return userPrompt;
    }

    public boolean isEmpty() {
        return empty;
    }
}
