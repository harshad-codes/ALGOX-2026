package com.algox.scholarship.security;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * In-memory Bearer token store mapping UUID tokens to authenticated user IDs.
 */
@Service
public class TokenService {

    private final Map<String, Long> tokenStore = new ConcurrentHashMap<>();

    public String createToken(Long userId) {
        String token = UUID.randomUUID().toString();
        tokenStore.put(token, userId);
        return token;
    }

    public Optional<Long> getUserId(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(tokenStore.get(token));
    }

    public void revokeToken(String token) {
        if (token != null) {
            tokenStore.remove(token);
        }
    }
}
