package com.algox.scholarship.controller;

import com.algox.scholarship.dto.ProfileUpdateRequest;
import com.algox.scholarship.model.Profile;
import com.algox.scholarship.security.AuthInterceptor;
import com.algox.scholarship.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ResponseEntity<Profile> getProfile(HttpServletRequest request) {
        Long userId = AuthInterceptor.getAuthenticatedUserId(request);
        return ResponseEntity.ok(profileService.getProfile(userId));
    }

    @PutMapping
    public ResponseEntity<Profile> updateProfile(
            HttpServletRequest request,
            @Valid @RequestBody ProfileUpdateRequest body) {
        Long userId = AuthInterceptor.getAuthenticatedUserId(request);
        return ResponseEntity.ok(profileService.updateProfile(userId, body));
    }
}
