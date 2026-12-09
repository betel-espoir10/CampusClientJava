package com.campus.client.core;


/**
 * Stores authentication information returned by CampusServer.
 *
 * The server remains responsible for identifying the authenticated user.
 */
public final class ClientSession {

    private String sessionId;
    private String username;

    public synchronized void establish(
            String sessionId, String username) {

        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException(
                    "Session ID must not be empty.");
        }

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username must not be empty.");
        }

        this.sessionId = sessionId;
        this.username = username;
    }

    public synchronized boolean isAuthenticated() {
        return sessionId != null && !sessionId.isBlank();
    }

    public synchronized String getSessionId() {
        return sessionId;
    }

    public synchronized String getUsername() {
        return username;
    }

    public synchronized void clear() {
        sessionId = null;
        username = null;
    }
}
