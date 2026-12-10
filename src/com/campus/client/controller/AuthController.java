package com.campus.client.controller;


import com.campus.client.model.User;
import com.campus.client.service.AuthService;

import java.util.concurrent.CompletableFuture;

// Coordinates authentication requests initiated by the presentation layer.
public final class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        if (authService == null) throw new IllegalArgumentException("AuthService is required.");
        this.authService = authService;
    }

    public CompletableFuture<User> login(String username, char[] password) {
        return authService.login(username, password);
    }

    public CompletableFuture<Boolean> logout() {
        return authService.logout();
    }
}
