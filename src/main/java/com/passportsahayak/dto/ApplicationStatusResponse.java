package com.passportsahayak.dto;

public class ApplicationStatusResponse {
    private String arn;
    private String status;
    private String applicationType;
    private String currentStage;

    public ApplicationStatusResponse() {}

    public ApplicationStatusResponse(String arn, String status, String applicationType, String currentStage) {
        this.arn = arn;
        this.status = status;
        this.applicationType = applicationType;
        this.currentStage = currentStage;
    }

    public String getArn() {
        return arn;
    }

    public void setArn(String arn) {
        this.arn = arn;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getApplicationType() {
        return applicationType;
    }

    public void setApplicationType(String applicationType) {
        this.applicationType = applicationType;
    }

    public String getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(String currentStage) {
        this.currentStage = currentStage;
    }
}
