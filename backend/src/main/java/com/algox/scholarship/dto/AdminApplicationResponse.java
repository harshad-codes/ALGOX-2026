package com.algox.scholarship.dto;

import java.time.LocalDateTime;

/**
 * Application summary returned to administrators for review and decisioning.
 */
public record AdminApplicationResponse(
        Long id,
        Long userId,
        String studentName,
        String studentEmail,
        Double marks,
        Double familyIncome,
        String category,
        String course,
        String state,
        Long scholarshipId,
        String scholarshipName,
        String scholarshipProvider,
        Double amount,
        String documentUrl,
        String status,
        String remark,
        LocalDateTime createdAt
) {
}
