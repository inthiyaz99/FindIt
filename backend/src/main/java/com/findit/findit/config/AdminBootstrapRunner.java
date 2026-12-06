package com.findit.findit.config;

import com.findit.findit.entity.Role;
import com.findit.findit.entity.User;
import com.findit.findit.entity.UserStatus;
import com.findit.findit.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class AdminBootstrapRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String bootstrapEmail;
    private final String bootstrapPassword;
    private final String bootstrapName;

    public AdminBootstrapRunner(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${findit.admin.bootstrap-email:}") String bootstrapEmail,
            @Value("${findit.admin.bootstrap-password:}") String bootstrapPassword,
            @Value("${findit.admin.bootstrap-name:FindIt Administrator}") String bootstrapName) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.bootstrapEmail = bootstrapEmail;
        this.bootstrapPassword = bootstrapPassword;
        this.bootstrapName = bootstrapName;
    }

    @Override
    public void run(String... args) {
        if (!StringUtils.hasText(bootstrapEmail) || !StringUtils.hasText(bootstrapPassword)) {
            return;
        }
        String normalizedEmail = bootstrapEmail.trim().toLowerCase();
        userRepository.findByEmailIgnoreCase(normalizedEmail).ifPresentOrElse(
            existing -> {
                if (existing.getRole() != Role.ADMIN) {
                    existing.setRole(Role.ADMIN);
                    userRepository.save(existing);
                    log.info("Promoted configured bootstrap user to ADMIN: {}", normalizedEmail);
                }
            },
            () -> {
                User admin = new User();
                admin.setFullName(bootstrapName.trim());
                admin.setEmail(normalizedEmail);
                admin.setPasswordHash(passwordEncoder.encode(bootstrapPassword));
                admin.setRole(Role.ADMIN);
                admin.setStatus(UserStatus.ACTIVE);
                userRepository.save(admin);
                log.info("Bootstrapped initial ADMIN account: {}", normalizedEmail);
            }
        );
    }
}
