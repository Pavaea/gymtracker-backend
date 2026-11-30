package com.gymtracker.backend.web;

import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import com.gymtracker.backend.web.dto.UserResponse;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/users")
public class AdminController {

    private final AppUserRepository appUserRepository;

    public AdminController(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @GetMapping
    public List<UserResponse> getUsers() {
        return appUserRepository.findAll().stream()
                .sorted(Comparator.comparing(AppUser::getUsername))
                .map(UserResponse::from)
                .toList();
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@AuthenticationPrincipal User admin, @PathVariable UUID userId) {
        AppUser user = appUserRepository
                .findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getUsername().equals(admin.getUsername())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Admins cannot delete themselves");
        }
        appUserRepository.delete(user);
    }
}
