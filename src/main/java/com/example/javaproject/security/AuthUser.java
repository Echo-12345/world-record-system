package com.example.javaproject.security;

import lombok.Data;

@Data
public class AuthUser {
    private Long userId;
    private String username;
    private String role;

    public AuthUser() {
    }

    public AuthUser(Long userId, String username, String role) {
        this.userId = userId;
        this.username = username;
        this.role = role;
    }
}
