package com.gymtracker.backend;

import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import com.gymtracker.backend.domain.user.Role;
import com.gymtracker.backend.service.DemoHistorySeeder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class DemoDataLoader implements CommandLineRunner {

    static final String USERNAME = "demo";
    static final String PASSWORD = "demo1234";

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DemoHistorySeeder seeder;

    public DemoDataLoader(AppUserRepository userRepository, PasswordEncoder passwordEncoder, DemoHistorySeeder seeder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.seeder = seeder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.findByUsername(USERNAME).isPresent()) {
            return;
        }
        AppUser demo = new AppUser();
        demo.setUsername(USERNAME);
        demo.setPasswordHash(passwordEncoder.encode(PASSWORD));
        demo.setRole(Role.USER);
        userRepository.save(demo);
        int workouts = seeder.seed(demo);
        log.info("Created demo user '{}' with {} workouts", USERNAME, workouts);
    }
}
