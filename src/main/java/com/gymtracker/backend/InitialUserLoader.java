package com.gymtracker.backend;

import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import com.gymtracker.backend.domain.user.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class InitialUserLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialUserLoader.class);

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.username}")
    private String adminUsername;

    @Value("${app.seed.password}")
    private String adminPassword;

    @Value("${app.seed.role:ADMIN}")
    private String adminRole;

    public InitialUserLoader(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (appUserRepository.findByUsername(adminUsername).isEmpty()) {
            AppUser admin = new AppUser();
            admin.setUsername(adminUsername);
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            admin.setRole(Role.valueOf(adminRole));
            appUserRepository.save(admin);
            log.info("Created admin user {}", adminUsername);
        } else {
            log.info("Admin user {} already exists", adminUsername);
        }
    }
}
