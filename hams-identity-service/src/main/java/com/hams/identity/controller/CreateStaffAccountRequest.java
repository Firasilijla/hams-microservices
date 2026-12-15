package com.hams.identity.controller;

import com.hams.identity.model.StaffRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateStaffAccountRequest(
        @NotBlank
        @Pattern(regexp = "[a-zA-Z0-9._-]{3,60}")
        String username,

        @NotBlank
        @Size(max = 150)
        String fullName,

        @NotBlank
        @Size(min = 12, max = 72)
        String password,

        @NotNull
        StaffRole role
) {
}