package com.makerly.config;

import com.makerly.entity.Role;
import com.makerly.entity.User;
import com.makerly.entity.UserStatus;
import com.makerly.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Optionally seeds an initial ADMIN user from environment variables if not already present.
 */
@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final AppProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminInitializer(AppProperties properties, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (properties.adminSeed() == null) {
            return;
        }
        String email = properties.adminSeed().email();
        String password = properties.adminSeed().password();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        if (userRepository.existsByEmailIgnoreCase(email.trim())) {
            return;
        }
        User admin = new User();
        admin.setEmail(email.trim().toLowerCase());
        admin.setFullName("Makerly Admin");
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        userRepository.save(admin);
        log.info("Seeded initial ADMIN account for {}", admin.getEmail());
    }
}
