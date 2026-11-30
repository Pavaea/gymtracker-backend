package com.gymtracker.backend.domain.user;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface AppUserRepository extends JpaRepository<AppUser, UUID> {
    Optional<AppUser> findByUsername(String username);

    long countByDemoTrue();

    @Modifying
    @Transactional
    @Query("delete from AppUser u where u.demo = true and u.createdAt < :cutoff")
    int deleteDemoUsersCreatedBefore(LocalDateTime cutoff);
}
