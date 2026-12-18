package com.algox.scholarship.dto;

import java.time.LocalDateTime;

public class ApplicationResponse {

    private Long id;
    private Long userId;
    private Long scholarshipId;
    private String scholarshipName;
    private String status;
    private String remark;
    private String documentUrl;
    private LocalDateTime createdAt;

    public ApplicationResponse() {
    }

    public ApplicationResponse(
            Long id,
            Long userId,
            Long scholarshipId,
            String scholarshipName,
            String status,
            String remark,
            String documentUrl,
            LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.scholarshipId = scholarshipId;
        this.scholarshipName = scholarshipName;
        this.status = status;
        this.remark = remark;
        this.documentUrl = documentUrl;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getScholarshipId() {
        return scholarshipId;
    }

    public void setScholarshipId(Long scholarshipId) {
        this.scholarshipId = scholarshipId;
    }

    public String getScholarshipName() {
        return scholarshipName;
    }

    public void setScholarshipName(String scholarshipName) {
        this.scholarshipName = scholarshipName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getDocumentUrl() {
        return documentUrl;
    }

    public void setDocumentUrl(String documentUrl) {
        this.documentUrl = documentUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
