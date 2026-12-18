package com.algox.scholarship.service;

import com.algox.scholarship.dto.ApplicationCreateRequest;
import com.algox.scholarship.dto.ApplicationResponse;
import com.algox.scholarship.exception.ApiException;
import com.algox.scholarship.model.Application;
import com.algox.scholarship.model.Scholarship;
import com.algox.scholarship.repository.ApplicationRepository;
import com.algox.scholarship.repository.ScholarshipRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles student scholarship application submission and listing.
 */
@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ScholarshipRepository scholarshipRepository;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            ScholarshipRepository scholarshipRepository) {
        this.applicationRepository = applicationRepository;
        this.scholarshipRepository = scholarshipRepository;
    }

    @Transactional
    public ApplicationResponse createApplication(Long userId, ApplicationCreateRequest request) {
        Scholarship scholarship = scholarshipRepository.findById(request.getScholarshipId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Scholarship not found"));

        if (applicationRepository.existsByUserIdAndScholarshipId(userId, scholarship.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already applied for this scholarship");
        }

        Application application = new Application(
                userId,
                scholarship.getId(),
                request.getDocumentUrl().trim()
        );
        Application saved = applicationRepository.save(application);
        return toResponse(saved, scholarship.getName());
    }

    public List<ApplicationResponse> getStudentApplications(Long userId) {
        List<Application> applications = applicationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        if (applications.isEmpty()) {
            return List.of();
        }

        Set<Long> scholarshipIds = applications.stream()
                .map(Application::getScholarshipId)
                .collect(Collectors.toSet());

        Map<Long, String> scholarshipNames = scholarshipRepository.findAllById(scholarshipIds).stream()
                .collect(Collectors.toMap(Scholarship::getId, Scholarship::getName));

        return applications.stream()
                .map(app -> toResponse(
                        app,
                        scholarshipNames.getOrDefault(app.getScholarshipId(), "Unknown Scholarship")))
                .toList();
    }

    private ApplicationResponse toResponse(Application application, String scholarshipName) {
        return new ApplicationResponse(
                application.getId(),
                application.getUserId(),
                application.getScholarshipId(),
                scholarshipName,
                application.getStatus(),
                application.getRemark(),
                application.getDocumentUrl(),
                application.getCreatedAt()
        );
    }
}
