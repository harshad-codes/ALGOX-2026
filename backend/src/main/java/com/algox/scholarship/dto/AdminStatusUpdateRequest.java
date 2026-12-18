package com.algox.scholarship.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for updating an application's review status and optional remark.
 */
public class AdminStatusUpdateRequest {

    @NotBlank(message = "Status is required")
    private String status;

    private String remark;

    public AdminStatusUpdateRequest() {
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
}
