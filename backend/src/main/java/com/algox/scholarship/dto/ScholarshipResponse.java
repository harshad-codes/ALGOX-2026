package com.algox.scholarship.dto;

import java.time.LocalDate;

/**
 * Scholarship listing item enriched with the authenticated student's eligibility status and reason.
 */
public record ScholarshipResponse(
        Long id,
        String name,
        String provider,
        Double amount,
        LocalDate deadline,
        Double minMarks,
        Double maxIncome,
        String category,
        String eligibleCourse,
        String eligibleState,
        boolean eligible,
        String reason
) {
}
