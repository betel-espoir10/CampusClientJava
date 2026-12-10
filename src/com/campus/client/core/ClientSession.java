package com.campus.client.core;


import com.campus.client.model.User;

/**
 * Stores authentication information returned by CampusServer.
 *
 * The server remains responsible for identifying the authenticated user.
 */
public final class ClientSession {

    private String sessionId;
    private User user;

    public synchronized void establish(String sessionId, User user) {
        if (sessionId == null || sessionId.isBlank() || user == null) {
            throw new IllegalArgumentException("A valid server session and user are required.");
        }
        this.sessionId = sessionId;
        this.user = user;
    }

    public synchronized boolean isAuthenticated() {
        return sessionId != null && !sessionId.isBlank() && user != null;
    }

    public synchronized String getSessionId() {
        return sessionId;
    }

    public synchronized User getUser() {
        return user;
    }

    public synchronized long getUserId() {
        return user == null ? -1L : user.getUserId();
    }

    public synchronized String getUsername() {
        return user == null ? null : user.getUsername();
    }

    public synchronized void updateUser(User updatedUser) {
        if (!isAuthenticated() || updatedUser == null
                || updatedUser.getUserId() != user.getUserId()) {
            throw new IllegalStateException("The updated profile does not belong to this session.");
        }
        user = updatedUser;
    }

    public synchronized void clear() {
        sessionId = null;
        user = null;
    }
}
