package com.algox.scholarship.service;

import com.algox.scholarship.dto.AdminApplicationResponse;
import com.algox.scholarship.dto.AdminStatusUpdateRequest;
import com.algox.scholarship.exception.ApiException;
import com.algox.scholarship.model.Application;
import com.algox.scholarship.model.Profile;
import com.algox.scholarship.model.Scholarship;
import com.algox.scholarship.model.User;
import com.algox.scholarship.repository.ApplicationRepository;
import com.algox.scholarship.repository.ProfileRepository;
import com.algox.scholarship.repository.ScholarshipRepository;
import com.algox.scholarship.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles administrative listing and approval/rejection of submitted scholarship applications.
 */
@Service
public class AdminApplicationService {

    private static final Set<String> ALLOWED_DECISION_STATUSES = Set.of(
            Application.STATUS_APPROVED,
            Application.STATUS_REJECTED
    );

    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ScholarshipRepository scholarshipRepository;

    public AdminApplicationService(
            ApplicationRepository applicationRepository,
            UserRepository userRepository,
            ProfileRepository profileRepository,
            ScholarshipRepository scholarshipRepository) {
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.scholarshipRepository = scholarshipRepository;
    }

    public List<AdminApplicationResponse> getAllApplications() {
        List<Application> applications = applicationRepository.findAllByOrderByCreatedAtDesc();
        if (applications.isEmpty()) {
            return List.of();
        }

        Set<Long> userIds = applications.stream()
                .map(Application::getUserId)
                .collect(Collectors.toSet());
        Set<Long> scholarshipIds = applications.stream()
                .map(Application::getScholarshipId)
                .collect(Collectors.toSet());

        Map<Long, User> usersById = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, Profile> profilesByUserId = profileRepository.findAll().stream()
                .filter(profile -> userIds.contains(profile.getUserId()))
                .collect(Collectors.toMap(Profile::getUserId, Function.identity(), (a, b) -> a));
        Map<Long, Scholarship> scholarshipsById = scholarshipRepository.findAllById(scholarshipIds).stream()
                .collect(Collectors.toMap(Scholarship::getId, Function.identity()));

        return applications.stream()
                .map(app -> toResponse(
                        app,
                        usersById.get(app.getUserId()),
                        profilesByUserId.get(app.getUserId()),
                        scholarshipsById.get(app.getScholarshipId())
                ))
                .toList();
    }

    @Transactional
    public AdminApplicationResponse updateApplicationStatus(Long applicationId, AdminStatusUpdateRequest request) {
        String normalizedStatus = normalizeAndValidateStatus(request.getStatus());

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found"));

        application.setStatus(normalizedStatus);
        application.setRemark(request.getRemark() == null ? "" : request.getRemark().trim());

        Application saved = applicationRepository.save(application);
        User student = userRepository.findById(saved.getUserId()).orElse(null);
        Profile profile = profileRepository.findByUserId(saved.getUserId()).orElse(null);
        Scholarship scholarship = scholarshipRepository.findById(saved.getScholarshipId()).orElse(null);

        return toResponse(saved, student, profile, scholarship);
    }

    private String normalizeAndValidateStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.trim().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Status is required");
        }
        String normalized = rawStatus.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_DECISION_STATUSES.contains(normalized)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status. Allowed values are APPROVED or REJECTED"
            );
        }
        return normalized;
    }

    private AdminApplicationResponse toResponse(
            Application application,
            User student,
            Profile profile,
            Scholarship scholarship) {
        return new AdminApplicationResponse(
                application.getId(),
                application.getUserId(),
                student != null ? student.getName() : "Unknown Student",
                student != null ? student.getEmail() : "",
                profile != null ? profile.getMarks() : null,
                profile != null ? profile.getFamilyIncome() : null,
                profile != null ? profile.getCategory() : null,
                profile != null ? profile.getCourse() : null,
                profile != null ? profile.getState() : null,
                application.getScholarshipId(),
                scholarship != null ? scholarship.getName() : "Unknown Scholarship",
                scholarship != null ? scholarship.getProvider() : "",
                scholarship != null ? scholarship.getAmount() : null,
                application.getDocumentUrl(),
                application.getStatus(),
                application.getRemark(),
                application.getCreatedAt()
        );
    }
}
