package com.algox.scholarship.controller;

import com.algox.scholarship.dto.ScholarshipResponse;
import com.algox.scholarship.security.AuthInterceptor;
import com.algox.scholarship.service.ScholarshipService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes scholarship listing with per-student eligibility evaluation.
 */
@RestController
@RequestMapping("/api/scholarships")
public class ScholarshipController {

    private final ScholarshipService scholarshipService;

    public ScholarshipController(ScholarshipService scholarshipService) {
        this.scholarshipService = scholarshipService;
    }

    @GetMapping
    public ResponseEntity<List<ScholarshipResponse>> getScholarships(HttpServletRequest request) {
        Long userId = AuthInterceptor.getAuthenticatedUserId(request);
        return ResponseEntity.ok(scholarshipService.getScholarshipsForStudent(userId));
    }
}
