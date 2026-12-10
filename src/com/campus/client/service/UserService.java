package com.campus.client.service;


import com.campus.client.core.AppContext;
import com.campus.client.model.User;
import com.campus.client.network.CampusServerConnection;
import com.campus.client.protocol.NetworkResponse;
import com.campus.client.util.ValidationUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.concurrent.CompletableFuture;

// Retrieves and updates the current authenticated user's profile.
public class UserService {

    private final CampusServerConnection connection;
    private final AppContext context;
    private final ObjectMapper mapper;

    public UserService(CampusServerConnection connection,
                       AppContext context, ObjectMapper mapper) {
        if (connection == null || context == null || mapper == null) {
            throw new IllegalArgumentException("Connection, context and mapper are required.");
        }
        this.connection = connection;
        this.context = context;
        this.mapper = mapper;
    }

    public CompletableFuture<User> getProfile() {
        requireAuthenticated();
        return connection.sendRequest("USER_GET_PROFILE", mapper.createObjectNode())
                .thenApply(this::readAndStoreUser);
    }

    public CompletableFuture<User> updateProfile(String fullName, String email) {
        requireAuthenticated();
        final String safeName;
        final String safeEmail;
        try {
            safeName = ValidationUtils.validateFullName(fullName);
            safeEmail = ValidationUtils.validateEmail(email);
        } catch (RuntimeException exception) {
            return CompletableFuture.failedFuture(exception);
        }

        ObjectNode payload = mapper.createObjectNode();
        // targetUserId is taken from the server-issued session model, not from arbitrary UI input.
        payload.put("targetUserId", context.getClientSession().getUserId());
        payload.put("fullName", safeName);
        payload.put("email", safeEmail);

        return connection.sendRequest("USER_UPDATE_PROFILE", payload)
                .thenApply(this::readAndStoreUser);
    }

    private User readAndStoreUser(NetworkResponse response) {
        User user = UserMapper.fromJson(ServerResponseSupport.requireData(response));
        context.getClientSession().updateUser(user);
        return user;
    }

    private void requireAuthenticated() {
        if (!context.getClientSession().isAuthenticated()) {
            throw new IllegalStateException("Authentication is required for this operation.");
        }
        if (!connection.isConnected()) {
            throw new IllegalStateException("The CampusServer connection is not available.");
        }
    }
}
