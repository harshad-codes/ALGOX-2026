package com.algox.scholarship.service;

import com.algox.scholarship.dto.LoginRequest;
import com.algox.scholarship.dto.LoginResponse;
import com.algox.scholarship.dto.RegisterRequest;
import com.algox.scholarship.dto.RegisterResponse;
import com.algox.scholarship.exception.ApiException;
import com.algox.scholarship.model.Profile;
import com.algox.scholarship.model.Role;
import com.algox.scholarship.model.User;
import com.algox.scholarship.repository.ProfileRepository;
import com.algox.scholarship.repository.UserRepository;
import com.algox.scholarship.security.TokenService;
import java.util.Locale;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles student registration and credential authentication with BCrypt and in-memory tokens.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final TokenService tokenService;

    public AuthService(
            UserRepository userRepository,
            ProfileRepository profileRepository,
            TokenService tokenService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.tokenService = tokenService;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }

        String passwordHash = BCrypt.hashpw(request.getPassword(), BCrypt.gensalt());
        User user = new User(request.getName().trim(), normalizedEmail, passwordHash, Role.STUDENT);
        User savedUser = userRepository.save(user);

        // Initialize an empty profile so GET /api/profile works immediately after registration.
        profileRepository.save(new Profile(savedUser.getId()));

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole().name(),
                "Registration successful"
        );
    }

    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!BCrypt.checkpw(request.getPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        String token = tokenService.createToken(user.getId());
        return new LoginResponse(token, user.getRole().name(), user.getName(), user.getId());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
