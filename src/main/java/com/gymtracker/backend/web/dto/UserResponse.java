package com.gymtracker.backend.web.dto;

import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.Role;
import java.util.UUID;

public record UserResponse(UUID id, String username, Role role) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRole());
    }
}
