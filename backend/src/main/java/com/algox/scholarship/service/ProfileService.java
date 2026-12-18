package com.algox.scholarship.service;

import com.algox.scholarship.dto.ProfileUpdateRequest;
import com.algox.scholarship.model.Profile;
import com.algox.scholarship.repository.ProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages reading and updating student eligibility profiles.
 */
@Service
public class ProfileService {

    private final ProfileRepository profileRepository;

    public ProfileService(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public Profile getProfile(Long userId) {
        return profileRepository.findByUserId(userId)
                .orElseGet(() -> profileRepository.save(new Profile(userId)));
    }

    @Transactional
    public Profile updateProfile(Long userId, ProfileUpdateRequest request) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseGet(() -> new Profile(userId));

        profile.setMarks(request.getMarks());
        profile.setFamilyIncome(request.getFamilyIncome());
        profile.setCategory(request.getCategory().trim());
        profile.setCourse(request.getCourse().trim());
        profile.setState(request.getState().trim());

        return profileRepository.save(profile);
    }
}
