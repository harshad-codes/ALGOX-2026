package com.algox.scholarship.controller;

import com.algox.scholarship.dto.ApplicationCreateRequest;
import com.algox.scholarship.dto.ApplicationResponse;
import com.algox.scholarship.security.AuthInterceptor;
import com.algox.scholarship.service.ApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> createApplication(
            HttpServletRequest request,
            @Valid @RequestBody ApplicationCreateRequest body) {
        Long userId = AuthInterceptor.getAuthenticatedUserId(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.createApplication(userId, body));
    }

    @GetMapping
    public ResponseEntity<List<ApplicationResponse>> getStudentApplications(HttpServletRequest request) {
        Long userId = AuthInterceptor.getAuthenticatedUserId(request);
        return ResponseEntity.ok(applicationService.getStudentApplications(userId));
    }
}
