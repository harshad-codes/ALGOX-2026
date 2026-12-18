package com.algox.scholarship.controller;

import com.algox.scholarship.dto.AdminApplicationResponse;
import com.algox.scholarship.dto.AdminStatusUpdateRequest;
import com.algox.scholarship.exception.ApiException;
import com.algox.scholarship.model.Role;
import com.algox.scholarship.model.User;
import com.algox.scholarship.security.AuthInterceptor;
import com.algox.scholarship.service.AdminApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administrative endpoints for reviewing and deciding scholarship applications.
 */
@RestController
@RequestMapping("/api/admin/applications")
public class AdminApplicationController {

    private final AdminApplicationService adminApplicationService;

    public AdminApplicationController(AdminApplicationService adminApplicationService) {
        this.adminApplicationService = adminApplicationService;
    }

    @GetMapping
    public ResponseEntity<List<AdminApplicationResponse>> getAllApplications(HttpServletRequest request) {
        requireAdmin(request);
        return ResponseEntity.ok(adminApplicationService.getAllApplications());
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AdminApplicationResponse> updateApplicationStatus(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody AdminStatusUpdateRequest body) {
        requireAdmin(request);
        return ResponseEntity.ok(adminApplicationService.updateApplicationStatus(id, body));
    }

    private void requireAdmin(HttpServletRequest request) {
        User user = AuthInterceptor.getAuthenticatedUser(request);
        if (user.getRole() != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: ADMIN role required");
        }
    }
}
