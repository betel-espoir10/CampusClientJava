package com.campus.client.service;


import com.campus.client.model.User;
import com.campus.client.model.enums.RoleName;
import com.fasterxml.jackson.databind.JsonNode;

// Converts the exact user JSON object emitted by RequestDispatcher into a client model.
final class UserMapper {

    private UserMapper() { }

    static User fromJson(JsonNode node) {
        if (node == null || !node.isObject()) {
            throw new IllegalStateException("CampusServer returned an invalid user object.");
        }
        try {
            long userId = requiredLong(node, "userId");
            RoleName role = RoleName.valueOf(requiredText(node, "role"));
            String fullName = requiredText(node, "fullName");
            String username = requiredText(node, "username");
            String email = requiredText(node, "email");
            boolean active = node.path("active").asBoolean(false);
            String createdAt = node.path("createdAt").isNull()
                    ? null : node.path("createdAt").asText(null);
            return new User(userId, role, fullName, username, email, active, createdAt);
        } catch (RuntimeException exception) {
            throw new IllegalStateException(
                    "CampusServer returned a user object that does not match the protocol.",
                    exception);
        }
    }

    private static long requiredLong(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.canConvertToLong() || value.asLong() <= 0) {
            throw new IllegalArgumentException("Invalid or missing field: " + field);
        }
        return value.asLong();
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Invalid or missing field: " + field);
        }
        return value.asText();
    }
}
