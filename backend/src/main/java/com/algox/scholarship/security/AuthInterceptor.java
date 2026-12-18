package com.algox.scholarship.security;

import com.algox.scholarship.exception.ApiException;
import com.algox.scholarship.model.Role;
import com.algox.scholarship.model.User;
import com.algox.scholarship.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Validates Bearer tokens on protected API routes, attaches the authenticated User
 * to request attributes, and enforces ADMIN role checks on /api/admin/** endpoints.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String AUTHENTICATED_USER_ATTR = "authenticatedUser";
    public static final String AUTHENTICATED_USER_ID_ATTR = "authenticatedUserId";

    private static final String BEARER_PREFIX = "Bearer ";

    private final TokenService tokenService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(
            TokenService tokenService,
            UserRepository userRepository,
            ObjectMapper objectMapper) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null
                || !authHeader.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            writeError(response, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
            return false;
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        Optional<Long> userIdOpt = tokenService.getUserId(token);
        if (userIdOpt.isEmpty()) {
            writeError(response, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
            return false;
        }

        Optional<User> userOpt = userRepository.findById(userIdOpt.get());
        if (userOpt.isEmpty()) {
            writeError(response, HttpStatus.UNAUTHORIZED, "Authenticated user no longer exists");
            return false;
        }

        User user = userOpt.get();
        request.setAttribute(AUTHENTICATED_USER_ATTR, user);
        request.setAttribute(AUTHENTICATED_USER_ID_ATTR, user.getId());

        String path = request.getRequestURI();
        if (isAdminRoute(path) && user.getRole() != Role.ADMIN) {
            writeError(response, HttpStatus.FORBIDDEN, "Access denied: ADMIN role required");
            return false;
        }

        return true;
    }

    private boolean isAdminRoute(String path) {
        return path != null && (path.equals("/api/admin") || path.startsWith("/api/admin/"));
    }

    public static Long getAuthenticatedUserId(HttpServletRequest request) {
        Object attr = request.getAttribute(AUTHENTICATED_USER_ID_ATTR);
        if (attr instanceof Long userId) {
            return userId;
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
    }

    public static User getAuthenticatedUser(HttpServletRequest request) {
        Object attr = request.getAttribute(AUTHENTICATED_USER_ATTR);
        if (attr instanceof User user) {
            return user;
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Map.of("error", message)));
    }
}
