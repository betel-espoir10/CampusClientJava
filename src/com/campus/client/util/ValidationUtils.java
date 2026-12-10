package com.campus.client.util;


import java.util.regex.Pattern;

/**
 * Client-side input checks for early feedback.
 * CampusServer always performs the authoritative validation.
 */
public final class ValidationUtils {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private ValidationUtils() { }

    public static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String validateFullName(String fullName) {
        String value = requireText(fullName, "Full name");
        if (value.length() < 2 || value.length() > 120) {
            throw new IllegalArgumentException("Full name must contain 2 to 120 characters.");
        }
        return value;
    }

    public static String validateEmail(String email) {
        String value = requireText(email, "Email");
        if (!EMAIL_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        return value;
    }

    public static String validateUsername(String username) {
        String value = requireText(username, "Username");
        if (value.length() < 3 || value.length() > 45) {
            throw new IllegalArgumentException("Username must contain 3 to 45 characters.");
        }
        return value;
    }

    public static void validatePassword(char[] password) {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password is required.");
        }
        if (password.length < 8) {
            throw new IllegalArgumentException("Password must contain at least 8 characters.");
        }
    }
}
