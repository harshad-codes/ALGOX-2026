package com.algox.scholarship.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

/**
 * Scholarship definition and eligibility criteria.
 */
@Entity
@Table(name = "scholarships")
public class Scholarship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String provider;

    @Column(nullable = false)
    private Double amount;

    @Column(nullable = false)
    private LocalDate deadline;

    private Double minMarks;

    private Double maxIncome;

    private String category;

    private String eligibleCourse;

    private String eligibleState;

    public Scholarship() {
    }

    public Scholarship(
            String name,
            String provider,
            Double amount,
            LocalDate deadline,
            Double minMarks,
            Double maxIncome,
            String category,
            String eligibleCourse,
            String eligibleState) {
        this.name = name;
        this.provider = provider;
        this.amount = amount;
        this.deadline = deadline;
        this.minMarks = minMarks;
        this.maxIncome = maxIncome;
        this.category = category;
        this.eligibleCourse = eligibleCourse;
        this.eligibleState = eligibleState;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public Double getMinMarks() {
        return minMarks;
    }

    public void setMinMarks(Double minMarks) {
        this.minMarks = minMarks;
    }

    public Double getMaxIncome() {
        return maxIncome;
    }

    public void setMaxIncome(Double maxIncome) {
        this.maxIncome = maxIncome;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getEligibleCourse() {
        return eligibleCourse;
    }

    public void setEligibleCourse(String eligibleCourse) {
        this.eligibleCourse = eligibleCourse;
    }

    public String getEligibleState() {
        return eligibleState;
    }

    public void setEligibleState(String eligibleState) {
        this.eligibleState = eligibleState;
    }
}
