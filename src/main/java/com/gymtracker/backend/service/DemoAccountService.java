package com.gymtracker.backend.service;

import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import com.gymtracker.backend.domain.user.Role;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class DemoAccountService {

    private static final Logger log = LoggerFactory.getLogger(DemoAccountService.class);

    private final AppUserRepository userRepository;
    private final DemoHistorySeeder seeder;
    private final DemoRateLimiter rateLimiter;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final int maxLive;
    private final Duration lifetime;

    public DemoAccountService(
            AppUserRepository userRepository,
            DemoHistorySeeder seeder,
            DemoRateLimiter rateLimiter,
            PasswordEncoder passwordEncoder,
            Clock clock,
            @Value("${app.demo.max-live}") int maxLive,
            @Value("${app.demo.lifetime}") Duration lifetime) {
        this.userRepository = userRepository;
        this.seeder = seeder;
        this.rateLimiter = rateLimiter;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.maxLive = maxLive;
        this.lifetime = lifetime;
    }

    public AppUser createDemoUser(String clientIp) {
        if (userRepository.countByDemoTrue() >= maxLive) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "All demo slots are in use");
        }
        if (!rateLimiter.tryAcquire(clientIp)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many demo accounts");
        }
        AppUser user = new AppUser();
        user.setUsername("demo-" + UUID.randomUUID().toString().substring(0, 8));
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setRole(Role.USER);
        user.setDemo(true);
        user.setCreatedAt(LocalDateTime.now(clock));
        userRepository.save(user);
        seeder.seed(user);
        return user;
    }

    @Scheduled(fixedDelayString = "${app.demo.cleanup-interval}")
    public void deleteExpiredDemoUsers() {
        int deleted = userRepository.deleteDemoUsersCreatedBefore(
                LocalDateTime.now(clock).minus(lifetime));
        rateLimiter.evictExpired();
        if (deleted > 0) {
            log.info("Deleted {} expired demo users", deleted);
        }
    }
}
