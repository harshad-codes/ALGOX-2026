package com.algox.scholarship.dto;

public class DocumentUploadResponse {

    private String documentUrl;

    public DocumentUploadResponse() {
    }

    public DocumentUploadResponse(String documentUrl) {
        this.documentUrl = documentUrl;
    }

    public String getDocumentUrl() {
        return documentUrl;
    }

    public void setDocumentUrl(String documentUrl) {
        this.documentUrl = documentUrl;
    }
}
