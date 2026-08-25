package com.passportsahayak.pii;

import java.util.Set;

public class PIIRedactionResult {

    private String redactedText;
    private Set<PIIType> detectedTypes;
    private int redactionCount;

    public PIIRedactionResult() {
    }

    public PIIRedactionResult(String redactedText, Set<PIIType> detectedTypes, int redactionCount) {
        this.redactedText = redactedText;
        this.detectedTypes = detectedTypes;
        this.redactionCount = redactionCount;
    }

    public String getRedactedText() {
        return redactedText;
    }

    public void setRedactedText(String redactedText) {
        this.redactedText = redactedText;
    }

    public Set<PIIType> getDetectedTypes() {
        return detectedTypes;
    }

    public void setDetectedTypes(Set<PIIType> detectedTypes) {
        this.detectedTypes = detectedTypes;
    }

    public int getRedactionCount() {
        return redactionCount;
    }

    public void setRedactionCount(int redactionCount) {
        this.redactionCount = redactionCount;
    }
}
