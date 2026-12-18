package com.algox.scholarship.dto;

/**
 * Deterministic eligibility evaluation outcome for a student-scholarship pair.
 */
public record EligibilityResult(boolean eligible, String reason) {
}
