package com.algox.scholarship.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for updating an application's review status and optional remark.
 */
public class AdminStatusUpdateRequest {

    @NotBlank(message = "Status is required")
    private String status;

    @Size(max = 1000, message = "Remark must not exceed 1000 characters")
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
