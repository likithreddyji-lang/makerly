package com.makerly.config;

import com.makerly.entity.Role;
import com.makerly.entity.User;
import com.makerly.entity.UserStatus;
import com.makerly.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds an initial ADMIN user from ADMIN_EMAIL / ADMIN_PASSWORD when not already present,
 * and enforces strong admin password requirements in the prod profile.
 */
@Component
public class AdminInitializer implements ApplicationRunner {

    public static final String OLD_DEFAULT_PASSWORD = "ChangeMeAdmin123!";
    public static final int MIN_PROD_PASSWORD_LENGTH = 12;

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final AppProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public AdminInitializer(AppProperties properties,
                            UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            Environment environment) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = resolveEmail();
        String password = resolvePassword();

        if (environment.acceptsProfiles(Profiles.of("prod"))) {
            validateProdAdminCredentials(email, password);
        }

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

    private String resolveEmail() {
        String envVal = environment.getProperty("ADMIN_EMAIL");
        if (envVal != null && !envVal.isBlank()) {
            return envVal;
        }
        return properties.adminSeed() != null ? properties.adminSeed().email() : null;
    }

    private String resolvePassword() {
        String envVal = environment.getProperty("ADMIN_PASSWORD");
        if (envVal != null && !envVal.isBlank()) {
            return envVal;
        }
        return properties.adminSeed() != null ? properties.adminSeed().password() : null;
    }

    private static void validateProdAdminCredentials(String email, String password) {
        if (email == null || email.isBlank()) {
            throw new IllegalStateException("ADMIN_EMAIL must be configured when running in prod profile.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("ADMIN_PASSWORD must be configured when running in prod profile.");
        }
        if (password.length() < MIN_PROD_PASSWORD_LENGTH) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD must be at least " + MIN_PROD_PASSWORD_LENGTH + " characters in prod profile.");
        }
        if (OLD_DEFAULT_PASSWORD.equals(password)) {
            throw new IllegalStateException("ADMIN_PASSWORD must not equal the old default password in prod profile.");
        }
    }
}
