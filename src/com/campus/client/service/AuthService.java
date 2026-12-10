package com.campus.client.service;


import com.campus.client.core.AppContext;
import com.campus.client.core.AppState;
import com.campus.client.model.User;
import com.campus.client.network.CampusServerConnection;
import com.campus.client.protocol.NetworkResponse;
import com.campus.client.util.ValidationUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;

// Handles login and logout using the existing persistent TLS connection.
public final class AuthService {

    private final CampusServerConnection connection;
    private final AppContext context;
    private final ObjectMapper mapper;

    public AuthService(CampusServerConnection connection,
                       AppContext context, ObjectMapper mapper) {
        if (connection == null || context == null || mapper == null) {
            throw new IllegalArgumentException("Connection, context and mapper are required.");
        }
        this.connection = connection;
        this.context = context;
        this.mapper = mapper;
    }

    public CompletableFuture<User> login(String username, char[] password) {
        final String safeUsername;
        try {
            safeUsername = ValidationUtils.validateUsername(username);
            ValidationUtils.validatePassword(password);
        } catch (RuntimeException exception) {
            return CompletableFuture.failedFuture(exception);
        }

        if (context.getClientSession().isAuthenticated()) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("A user is already authenticated on this client."));
        }
        if (!connection.isConnected()) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Connect to CampusServer before logging in."));
        }

        // JSON serialization requires a String; clear the supplied char array immediately afterwards.
        String passwordValue = new String(password);
        Arrays.fill(password, '\0');

        ObjectNode payload = mapper.createObjectNode();
        payload.put("username", safeUsername);
        payload.put("password", passwordValue);

        return connection.sendRequest("AUTH_LOGIN", payload)
                .thenApply(response -> establishSession(response));
    }

    private User establishSession(NetworkResponse response) {
        var data = ServerResponseSupport.requireData(response);
        String sessionId = data.path("sessionId").asText(null);
        User user = UserMapper.fromJson(data.get("user"));

        context.getClientSession().establish(sessionId, user);
        context.setAppState(AppState.AUTHENTICATED);
        return user;
    }

    public CompletableFuture<Boolean> logout() {
        if (!context.getClientSession().isAuthenticated()) {
            return CompletableFuture.completedFuture(false);
        }
        if (!connection.isConnected()) {
            // The server invalidates connection-bound sessions when the TCP connection ends.
            context.getClientSession().clear();
            context.setAppState(AppState.DISCONNECTED);
            return CompletableFuture.completedFuture(false);
        }

        return connection.sendRequest("AUTH_LOGOUT", mapper.createObjectNode())
                .thenApply(response -> {
                    var data = ServerResponseSupport.requireData(response);
                    boolean loggedOut = data.path("loggedOut").asBoolean(false);
                    if (loggedOut) {
                        context.getClientSession().clear();
                        context.setAppState(AppState.CONNECTED);
                    }
                    return loggedOut;
                });
    }
}
