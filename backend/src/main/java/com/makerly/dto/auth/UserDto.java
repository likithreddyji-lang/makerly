package com.makerly.dto.auth;

import com.makerly.entity.Role;
import com.makerly.entity.User;
import com.makerly.entity.UserStatus;

public record UserDto(
        Long id,
        String email,
        String fullName,
        String phone,
        Role role,
        UserStatus status
) {
    public static UserDto from(User user) {
        return new UserDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRole(),
                user.getStatus()
        );
    }
}
