package com.campus.client.service;


import com.campus.client.model.User;
import com.campus.client.network.CampusServerConnection;
import com.campus.client.util.ValidationUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;

// Public student registration. This operation is intentionally available before login.
public final class StudentRegistrationService {

    private final CampusServerConnection connection;
    private final ObjectMapper mapper;

    public StudentRegistrationService(CampusServerConnection connection,
                                      ObjectMapper mapper) {
        if (connection == null || mapper == null) {
            throw new IllegalArgumentException("Connection and mapper are required.");
        }
        this.connection = connection;
        this.mapper = mapper;
    }

    public CompletableFuture<User> registerStudent(String fullName, String username,
                                                   String email, char[] password) {
        final String safeName;
        final String safeUsername;
        final String safeEmail;
        try {
            safeName = ValidationUtils.validateFullName(fullName);
            safeUsername = ValidationUtils.validateUsername(username);
            safeEmail = ValidationUtils.validateEmail(email);
            ValidationUtils.validatePassword(password);
        } catch (RuntimeException exception) {
            return CompletableFuture.failedFuture(exception);
        }

        if (!connection.isConnected()) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Connect to CampusServer before registering."));
        }

        String passwordValue = new String(password);
        Arrays.fill(password, '\0');

        ObjectNode payload = mapper.createObjectNode();
        payload.put("fullName", safeName);
        payload.put("username", safeUsername);
        payload.put("email", safeEmail);
        payload.put("password", passwordValue);

        return connection.sendRequest("USER_REGISTER_STUDENT", payload)
                .thenApply(response ->
                        UserMapper.fromJson(ServerResponseSupport.requireData(response)));
    }
}
