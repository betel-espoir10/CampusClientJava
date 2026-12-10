package com.campus.client.controller;


import com.campus.client.model.User;
import com.campus.client.service.StudentRegistrationService;

import java.util.concurrent.CompletableFuture;

// Coordinates public student registration from the login screen.
public final class StudentRegistrationController {

    private final StudentRegistrationService registrationService;

    public StudentRegistrationController(StudentRegistrationService registrationService) {
        if (registrationService == null) {
            throw new IllegalArgumentException("StudentRegistrationService is required.");
        }
        this.registrationService = registrationService;
    }

    public CompletableFuture<User> register(String fullName, String username,
                                            String email, char[] password) {
        return registrationService.registerStudent(fullName, username, email, password);
    }
}
