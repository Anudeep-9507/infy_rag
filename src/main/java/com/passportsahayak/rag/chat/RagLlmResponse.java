package com.passportsahayak.rag.chat;

/**
 * DTO representing the response from the LLM.
 */
public class RagLlmResponse {

    private final String answer;
    private final boolean success;
    private final String errorMessage;

    public RagLlmResponse(String answer, boolean success, String errorMessage) {
        this.answer = answer;
        this.success = success;
        this.errorMessage = errorMessage;
    }

    public String getAnswer() {
        return answer;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
