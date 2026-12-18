package com.algox.scholarship.config;

import com.algox.scholarship.model.Role;
import com.algox.scholarship.model.User;
import com.algox.scholarship.repository.UserRepository;
import java.util.Locale;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds a single demo ADMIN account on startup if it does not already exist.
 */
@Component
public class AdminSeeder implements CommandLineRunner {

    public static final String DEMO_ADMIN_NAME = "Portal Admin";
    public static final String DEMO_ADMIN_EMAIL = "admin@algox.com";
    public static final String DEMO_ADMIN_PASSWORD = "Admin@123";

    private final UserRepository userRepository;

    public AdminSeeder(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {
        String normalizedEmail = DEMO_ADMIN_EMAIL.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            return;
        }

        String passwordHash = BCrypt.hashpw(DEMO_ADMIN_PASSWORD, BCrypt.gensalt());
        User admin = new User(DEMO_ADMIN_NAME, normalizedEmail, passwordHash, Role.ADMIN);
        userRepository.save(admin);
    }
}
