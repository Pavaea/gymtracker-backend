package com.gymtracker.backend.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotNull @Pattern(regexp = "[a-zA-Z0-9_.-]{3,30}") String username,
        @NotNull @Size(min = 8, max = 72) String password) {}
