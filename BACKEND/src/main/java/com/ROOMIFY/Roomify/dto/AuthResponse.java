package com.ROOMIFY.Roomify.dto;


import com.ROOMIFY.Roomify.model.User;

public class AuthResponse {
    private boolean success;
    private String token;
    private User user;
    private String message;
    private boolean requiresRoleSelection;
    private String email;
    private String name;
    private Long expiresAt;
    private Long sessionDurationMs;

    public AuthResponse(boolean success, String token, User user, String message) {
        this.success = success;
        this.token = token;
        this.user = user;
        this.message = message;
    }

    public AuthResponse(boolean success, String token, User user, String message, Long expiresAt, Long sessionDurationMs) {
        this(success, token, user, message);
        this.expiresAt = expiresAt;
        this.sessionDurationMs = sessionDurationMs;
    }

    // Getters and Setters
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public boolean isRequiresRoleSelection() { return requiresRoleSelection; }
    public void setRequiresRoleSelection(boolean requiresRoleSelection) { this.requiresRoleSelection = requiresRoleSelection; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Long getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Long expiresAt) { this.expiresAt = expiresAt; }

    public Long getSessionDurationMs() { return sessionDurationMs; }
    public void setSessionDurationMs(Long sessionDurationMs) { this.sessionDurationMs = sessionDurationMs; }
}
