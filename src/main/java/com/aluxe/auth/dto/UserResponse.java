package com.aluxe.auth.dto;

import com.aluxe.user.model.Role;
import com.aluxe.user.model.User;

public record UserResponse(Long id, String email, String name, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getName(), user.getRole());
    }
}
