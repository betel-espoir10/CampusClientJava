package com.campus.client.service;

import com.campus.client.core.AppContext;
import com.campus.client.model.EmailRecipient;
import com.campus.client.model.InternalEmail;
import com.campus.client.model.User;
import com.campus.client.network.CampusServerConnection;
import com.campus.client.protocol.NetworkResponse;
import com.campus.client.util.ValidationUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Client API for the authenticated user's internal email mailbox. */
public final class InternalEmailService {
    private static final int DEFAULT_LIMIT = 500;
    private static final int MAX_SUBJECT_LENGTH = 200;
    private static final int MAX_BODY_LENGTH = 20_000;

    private final CampusServerConnection connection;
    private final AppContext context;
    private final ObjectMapper mapper;

    public InternalEmailService(CampusServerConnection connection,
                                AppContext context, ObjectMapper mapper) {
        if (connection == null || context == null || mapper == null) {
            throw new IllegalArgumentException("Connection, context and mapper are required.");
        }
        this.connection = connection;
        this.context = context;
        this.mapper = mapper;
    }

    public CompletableFuture<List<EmailRecipient>> getInbox(boolean includeArchived) {
        requireAvailable();
        ObjectNode payload = mapper.createObjectNode();
        payload.put("includeArchived", includeArchived);
        payload.put("limit", DEFAULT_LIMIT);
        payload.put("offset", 0);
        return connection.sendRequest("EMAIL_INBOX", payload)
                .thenApply(response -> parseRecipients(requireArray(response)));
    }

    public CompletableFuture<List<EmailRecipient>> getArchived() {
        requireAvailable();
        ObjectNode payload = mapper.createObjectNode();
        payload.put("limit", DEFAULT_LIMIT);
        payload.put("offset", 0);
        return connection.sendRequest("EMAIL_ARCHIVED", payload)
                .thenApply(response -> parseRecipients(requireArray(response)));
    }

    public CompletableFuture<List<EmailRecipient>> getUnread() {
        requireAvailable();
        return connection.sendRequest("EMAIL_UNREAD", mapper.createObjectNode())
                .thenApply(response -> parseRecipients(requireArray(response)));
    }

    public CompletableFuture<List<InternalEmail>> getSent() {
        requireAvailable();
        ObjectNode payload = mapper.createObjectNode();
        payload.put("limit", DEFAULT_LIMIT);
        payload.put("offset", 0);
        return connection.sendRequest("EMAIL_SENT", payload)
                .thenApply(response -> parseEmails(requireArray(response)));
    }

    public CompletableFuture<Long> countUnread() {
        requireAvailable();
        return connection.sendRequest("EMAIL_COUNT_UNREAD", mapper.createObjectNode())
                .thenApply(response -> {
                    JsonNode count = ServerResponseSupport.requireData(response).get("count");
                    if (count == null || !count.canConvertToLong() || count.asLong() < 0) {
                        throw new IllegalStateException("CampusServer returned an invalid unread count.");
                    }
                    return count.asLong();
                });
    }

    public CompletableFuture<Boolean> markAsRead(long recipientId) {
        requireAvailable();
        if (recipientId <= 0) return CompletableFuture.failedFuture(
                new IllegalArgumentException("Recipient identifier must be positive."));
        ObjectNode payload = mapper.createObjectNode().put("recipientId", recipientId);
        return connection.sendRequest("EMAIL_MARK_READ", payload)
                .thenApply(response -> ServerResponseSupport.requireData(response)
                        .path("updated").asBoolean(false));
    }

    public CompletableFuture<Boolean> archive(long recipientId) {
        requireAvailable();
        if (recipientId <= 0) return CompletableFuture.failedFuture(
                new IllegalArgumentException("Recipient identifier must be positive."));
        ObjectNode payload = mapper.createObjectNode().put("recipientId", recipientId);
        return connection.sendRequest("EMAIL_ARCHIVE", payload)
                .thenApply(response -> ServerResponseSupport.requireData(response)
                        .path("updated").asBoolean(false));
    }

    public CompletableFuture<InternalEmail> send(List<Long> recipientIds,
                                                 String subject, String body) {
        requireAvailable();
        if (recipientIds == null || recipientIds.isEmpty()) return CompletableFuture.failedFuture(
                new IllegalArgumentException("Select at least one recipient."));
        if (new HashSet<>(recipientIds).size() != recipientIds.size()) return CompletableFuture.failedFuture(
                new IllegalArgumentException("Duplicate recipients are not allowed."));
        long currentUserId = context.getClientSession().getUserId();
        if (recipientIds.stream().anyMatch(id -> id == null || id <= 0 || id == currentUserId)) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Choose valid recipients other than yourself."));
        }
        final String safeSubject;
        final String safeBody;
        try {
            safeSubject = ValidationUtils.requireText(subject, "Subject");
            safeBody = ValidationUtils.requireText(body, "Message");
            if (safeSubject.length() > MAX_SUBJECT_LENGTH) {
                throw new IllegalArgumentException("Subject cannot exceed 200 characters.");
            }
            if (safeBody.length() > MAX_BODY_LENGTH) {
                throw new IllegalArgumentException("Message cannot exceed 20000 characters.");
            }
        } catch (IllegalArgumentException error) {
            return CompletableFuture.failedFuture(error);
        }
        ObjectNode payload = mapper.createObjectNode();
        ArrayNode ids = payload.putArray("recipientIds");
        recipientIds.forEach(ids::add);
        payload.put("subject", safeSubject);
        payload.put("body", safeBody);
        return connection.sendRequest("EMAIL_SEND", payload)
                .thenApply(response -> parseEmail(ServerResponseSupport.requireData(response)));
    }

    public CompletableFuture<List<User>> getActiveUsers() {
        requireAvailable();
        return connection.sendRequest("USER_LIST_ACTIVE", mapper.createObjectNode())
                .thenApply(response -> {
                    List<User> users = new ArrayList<>();
                    long self = context.getClientSession().getUserId();
                    for (JsonNode node : requireArray(response)) {
                        User user = UserMapper.fromJson(node);
                        if (user.getUserId() != self) users.add(user);
                    }
                    return List.copyOf(users);
                });
    }

    private void requireAvailable() {
        if (!context.getClientSession().isAuthenticated()) {
            throw new IllegalStateException("Authentication is required for internal email.");
        }
        if (!connection.isConnected()) {
            throw new IllegalStateException("The CampusServer connection is not available.");
        }
    }

    private JsonNode requireArray(NetworkResponse response) {
        JsonNode data = ServerResponseSupport.requireData(response);
        if (!data.isArray()) throw new IllegalStateException(
                "CampusServer returned an invalid email list.");
        return data;
    }

    private List<EmailRecipient> parseRecipients(JsonNode array) {
        List<EmailRecipient> result = new ArrayList<>();
        for (JsonNode node : array) {
            result.add(new EmailRecipient(requiredLong(node, "recipientId"),
                    parseEmail(requiredObject(node, "email")), requiredLong(node, "userId"),
                    requiredText(node, "receivedAt"), optionalText(node, "readAt"),
                    optionalText(node, "archivedAt")));
        }
        return List.copyOf(result);
    }

    private List<InternalEmail> parseEmails(JsonNode array) {
        List<InternalEmail> result = new ArrayList<>();
        for (JsonNode node : array) result.add(parseEmail(node));
        return List.copyOf(result);
    }

    private InternalEmail parseEmail(JsonNode node) {
        if (node == null || !node.isObject()) throw new IllegalStateException(
                "CampusServer returned an invalid email.");
        return new InternalEmail(requiredLong(node, "emailId"), requiredLong(node, "senderId"),
                requiredText(node, "subject"), requiredText(node, "body"),
                requiredText(node, "sentAt"));
    }

    private static JsonNode requiredObject(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isObject()) throw new IllegalStateException(
                "CampusServer returned an invalid " + field + ".");
        return value;
    }

    private static long requiredLong(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.canConvertToLong() || value.asLong() <= 0) {
            throw new IllegalStateException("CampusServer returned an invalid " + field + ".");
        }
        return value.asLong();
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isTextual() || value.asText().isBlank()) {
            throw new IllegalStateException("CampusServer returned an invalid " + field + ".");
        }
        return value.asText();
    }

    private static String optionalText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText(null);
    }
}
