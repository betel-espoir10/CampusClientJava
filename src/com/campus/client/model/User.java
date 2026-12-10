package com.campus.client.model;


import com.campus.client.model.enums.RoleName;

/**
 * Read-only client representation of a user returned by CampusServer.
 * The server remains the source of truth for account data and permissions.
 */
public final class User {

    private final long userId;
    private final RoleName role;
    private final String fullName;
    private final String username;
    private final String email;
    private final boolean active;
    private final String createdAt;

    public User(long userId, RoleName role, String fullName, String username,
                String email, boolean active, String createdAt) {
        if (userId <= 0 || role == null || isBlank(fullName)
                || isBlank(username) || isBlank(email)) {
            throw new IllegalArgumentException("The server returned an incomplete user profile.");
        }
        this.userId = userId;
        this.role = role;
        this.fullName = fullName;
        this.username = username;
        this.email = email;
        this.active = active;
        this.createdAt = createdAt;
    }

    public long getUserId() { return userId; }
    public RoleName getRole() { return role; }
    public String getFullName() { return fullName; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public boolean isActive() { return active; }
    public String getCreatedAt() { return createdAt; }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public String toString() {
        return fullName + " (" + username + ", " + role + ")";
    }
}
