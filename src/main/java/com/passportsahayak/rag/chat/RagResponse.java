package com.passportsahayak.rag.chat;

import com.passportsahayak.rag.citation.Citation;
import java.util.List;
import java.util.Collections;

public class RagResponse {
    private String sessionId;
    private String answer;
    private List<Citation> citations;
    private boolean escalated;

    public RagResponse() {}

    public RagResponse(String answer, List<Citation> citations, boolean escalated) {
        this.answer = answer;
        this.citations = citations != null ? citations : Collections.emptyList();
        this.escalated = escalated;
    }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }

    public List<Citation> getCitations() { return citations; }
    public void setCitations(List<Citation> citations) { this.citations = citations; }

    public boolean isEscalated() { return escalated; }
    public void setEscalated(boolean escalated) { this.escalated = escalated; }
}
