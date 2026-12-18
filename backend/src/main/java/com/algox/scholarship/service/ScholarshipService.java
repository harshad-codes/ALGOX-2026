package com.algox.scholarship.service;

import com.algox.scholarship.dto.EligibilityResult;
import com.algox.scholarship.dto.ScholarshipResponse;
import com.algox.scholarship.model.Profile;
import com.algox.scholarship.model.Scholarship;
import com.algox.scholarship.repository.ProfileRepository;
import com.algox.scholarship.repository.ScholarshipRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Lists available scholarships enriched with deterministic eligibility evaluations
 * for the authenticated student's profile.
 */
@Service
public class ScholarshipService {

    private final ScholarshipRepository scholarshipRepository;
    private final ProfileRepository profileRepository;
    private final EligibilityService eligibilityService;

    public ScholarshipService(
            ScholarshipRepository scholarshipRepository,
            ProfileRepository profileRepository,
            EligibilityService eligibilityService) {
        this.scholarshipRepository = scholarshipRepository;
        this.profileRepository = profileRepository;
        this.eligibilityService = eligibilityService;
    }

    public List<ScholarshipResponse> getScholarshipsForStudent(Long userId) {
        Profile profile = profileRepository.findByUserId(userId).orElse(null);
        List<Scholarship> scholarships = scholarshipRepository.findAllByOrderByDeadlineAsc();

        return scholarships.stream()
                .map(scholarship -> toResponse(scholarship, eligibilityService.evaluate(profile, scholarship)))
                .toList();
    }

    private ScholarshipResponse toResponse(Scholarship scholarship, EligibilityResult result) {
        return new ScholarshipResponse(
                scholarship.getId(),
                scholarship.getName(),
                scholarship.getProvider(),
                scholarship.getAmount(),
                scholarship.getDeadline(),
                scholarship.getMinMarks(),
                scholarship.getMaxIncome(),
                scholarship.getCategory(),
                scholarship.getEligibleCourse(),
                scholarship.getEligibleState(),
                result.eligible(),
                result.reason()
        );
    }
}
