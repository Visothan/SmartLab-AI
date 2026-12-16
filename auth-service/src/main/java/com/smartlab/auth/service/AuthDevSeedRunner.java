package com.smartlab.auth.service;

import com.smartlab.auth.entity.User;
import com.smartlab.auth.entity.UserRole;
import com.smartlab.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Replaces Flyway seed placeholder password markers with real BCrypt hashes
 * on development startup so seeded accounts work immediately without storing
 * hardcoded credentials in plaintext.
 */
@Component
@ConditionalOnProperty(name = "smartlab.seed.dev-users-enabled", havingValue = "true", matchIfMissing = true)
public class AuthDevSeedRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AuthDevSeedRunner.class);
    private static final String PLACEHOLDER = "$2a$10$DEVSEEDPLACEHOLDERHASH000000000000000000000000000000";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthDevSeedRunner(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        List<User> users = userRepository.findAll();
        int updated = 0;
        for (User user : users) {
            if (PLACEHOLDER.equals(user.getPassword())) {
                String rawPassword = switch (user.getRole()) {
                    case ADMIN -> "admin123";
                    case FACULTY -> "faculty123";
                    case TECHNICIAN -> "tech123";
                    case STUDENT -> "student123";
                };
                user.setPassword(passwordEncoder.encode(rawPassword));
                userRepository.save(user);
                updated++;
            }
        }
        if (updated > 0) {
            log.info("Initialized BCrypt passwords for {} seeded development users", updated);
        }
    }
}
