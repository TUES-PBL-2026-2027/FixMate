package com.fixmate.presentation.dto;

import com.fixmate.domain.Role;

public record UpdateUserRoleRequest(
        Role role
) {
}
