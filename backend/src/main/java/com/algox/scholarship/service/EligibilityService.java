package com.algox.scholarship.service;

import com.algox.scholarship.dto.EligibilityResult;
import com.algox.scholarship.model.Profile;
import com.algox.scholarship.model.Scholarship;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * Deterministic rule-based engine that evaluates whether a student profile satisfies
 * all eligibility criteria for a scholarship and explains every unmet requirement.
 */
@Service
public class EligibilityService {

    /**
     * Evaluates all applicable scholarship rules against the given student profile.
     * Incomplete or missing profiles are never marked eligible.
     */
    public EligibilityResult evaluate(Profile profile, Scholarship scholarship) {
        Objects.requireNonNull(scholarship, "Scholarship must not be null");

        if (profile == null) {
            return new EligibilityResult(
                    false,
                    "Student profile not found. Please complete your marks, family income, category, course, and state to check eligibility."
            );
        }

        List<String> missingFields = new ArrayList<>();
        List<String> failedCriteria = new ArrayList<>();

        evaluateMarks(profile, scholarship, missingFields, failedCriteria);
        evaluateIncome(profile, scholarship, missingFields, failedCriteria);
        evaluateTextCriterion(
                "category",
                "category",
                profile.getCategory(),
                scholarship.getCategory(),
                missingFields,
                failedCriteria
        );
        evaluateTextCriterion(
                "course",
                "eligible course",
                profile.getCourse(),
                scholarship.getEligibleCourse(),
                missingFields,
                failedCriteria
        );
        evaluateTextCriterion(
                "state",
                "eligible state",
                profile.getState(),
                scholarship.getEligibleState(),
                missingFields,
                failedCriteria
        );

        if (missingFields.isEmpty() && failedCriteria.isEmpty()) {
            return new EligibilityResult(
                    true,
                    "Eligible: meets marks, family income, category, course, and state criteria."
            );
        }

        List<String> reasons = new ArrayList<>();
        if (!missingFields.isEmpty()) {
            reasons.add("Incomplete profile: missing " + formatHumanList(missingFields));
        }
        reasons.addAll(failedCriteria);

        return new EligibilityResult(false, String.join("; ", reasons) + ".");
    }

    private void evaluateMarks(
            Profile profile,
            Scholarship scholarship,
            List<String> missingFields,
            List<String> failedCriteria) {
        Double studentMarks = profile.getMarks();
        if (studentMarks == null) {
            missingFields.add("marks");
            return;
        }
        if (studentMarks < 0 || studentMarks > 100) {
            failedCriteria.add("Marks must be between 0% and 100%");
            return;
        }
        Double minMarks = scholarship.getMinMarks();
        if (minMarks != null && studentMarks < minMarks) {
            failedCriteria.add(String.format(
                    Locale.ROOT,
                    "Marks %s%% are below minimum required %s%%",
                    formatNumber(studentMarks),
                    formatNumber(minMarks)
            ));
        }
    }

    private void evaluateIncome(
            Profile profile,
            Scholarship scholarship,
            List<String> missingFields,
            List<String> failedCriteria) {
        Double familyIncome = profile.getFamilyIncome();
        if (familyIncome == null) {
            missingFields.add("family income");
            return;
        }
        if (familyIncome < 0) {
            failedCriteria.add("Family income cannot be negative");
            return;
        }
        Double maxIncome = scholarship.getMaxIncome();
        if (maxIncome != null && familyIncome > maxIncome) {
            failedCriteria.add(String.format(
                    Locale.ROOT,
                    "Family income Rs. %s exceeds maximum limit of Rs. %s",
                    formatAmount(familyIncome),
                    formatAmount(maxIncome)
            ));
        }
    }

    private void evaluateTextCriterion(
            String fieldLabel,
            String criterionLabel,
            String studentValue,
            String requiredValue,
            List<String> missingFields,
            List<String> failedCriteria) {
        if (isBlank(studentValue)) {
            missingFields.add(fieldLabel);
            return;
        }
        if (isWildcard(requiredValue)) {
            return;
        }
        String normalizedStudent = studentValue.trim();
        String normalizedRequired = requiredValue.trim();
        if (!normalizedStudent.equalsIgnoreCase(normalizedRequired)) {
            failedCriteria.add(String.format(
                    "%s '%s' does not match required %s '%s'",
                    capitalize(fieldLabel),
                    normalizedStudent,
                    criterionLabel,
                    normalizedRequired
            ));
        }
    }

    private boolean isWildcard(String value) {
        if (isBlank(value)) {
            return true;
        }
        String trimmed = value.trim();
        return "ANY".equalsIgnoreCase(trimmed) || "ALL".equalsIgnoreCase(trimmed);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String formatNumber(double value) {
        DecimalFormat format = new DecimalFormat("0.##");
        return format.format(value);
    }

    private String formatAmount(double value) {
        DecimalFormat format = new DecimalFormat("#,##0.##");
        return format.format(value);
    }

    private String capitalize(String value) {
        if (value.isEmpty()) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private String formatHumanList(List<String> items) {
        if (items.size() == 1) {
            return items.get(0);
        }
        if (items.size() == 2) {
            return items.get(0) + " and " + items.get(1);
        }
        return String.join(", ", items.subList(0, items.size() - 1))
                + ", and "
                + items.get(items.size() - 1);
    }
}
