package com.campus.client.controller;


import com.campus.client.model.User;
import com.campus.client.service.UserService;

import java.util.concurrent.CompletableFuture;

// Coordinates profile operations initiated by the presentation layer.
public final class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        if (userService == null) throw new IllegalArgumentException("UserService is required.");
        this.userService = userService;
    }

    public CompletableFuture<User> getProfile() {
        return userService.getProfile();
    }

    public CompletableFuture<User> updateProfile(String fullName, String email) {
        return userService.updateProfile(fullName, email);
    }
}
