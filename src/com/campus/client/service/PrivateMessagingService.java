package com.campus.client.service;

import com.campus.client.core.AppContext;
import com.campus.client.model.PrivateConversationSummary;
import com.campus.client.model.PrivateMessage;
import com.campus.client.model.User;
import com.campus.client.network.CampusServerConnection;
import com.campus.client.protocol.NetworkResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Client API for the authenticated user's one-to-one messaging workflows. */

public final class PrivateMessagingService {

    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_MESSAGE_LENGTH = 5000;

    private final CampusServerConnection connection;
    private final AppContext context;
    private final ObjectMapper mapper;

    public PrivateMessagingService(CampusServerConnection connection,
                                   AppContext context, ObjectMapper mapper) {
        if (connection == null || context == null || mapper == null) {
            throw new IllegalArgumentException("Connection, context and mapper are required.");
        }
        this.connection = connection;
        this.context = context;
        this.mapper = mapper;
    }

    public CompletableFuture<List<PrivateConversationSummary>> getRecentConversations() {
        requireAvailable();
        ObjectNode payload = mapper.createObjectNode();
        payload.put("limit", DEFAULT_LIMIT);
        payload.put("offset", 0);
        return connection.sendRequest("PRIVATE_CONVERSATIONS", payload)
                .thenApply(response -> parseConversationSummaries(requireArray(response)));
    }

    public CompletableFuture<List<PrivateMessage>> getConversation(long otherUserId) {
        requireAvailable();
        if (otherUserId <= 0 || otherUserId == context.getClientSession().getUserId()) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Select another valid campus user."));
        }
        ObjectNode payload = mapper.createObjectNode();
        payload.put("otherUserId", otherUserId);
        payload.put("limit", DEFAULT_LIMIT);
        payload.put("offset", 0);
        return connection.sendRequest("PRIVATE_CONVERSATION", payload)
                .thenApply(response -> parseMessages(requireArray(response)));
    }

    public CompletableFuture<List<User>> getActiveUsers() {
        requireAvailable();
        return connection.sendRequest("USER_LIST_ACTIVE", mapper.createObjectNode())
                .thenApply(response -> {
                    List<User> users = new ArrayList<>();
                    for (JsonNode node : requireArray(response)) {
                        User user = UserMapper.fromJson(node);
                        if (user.getUserId() != context.getClientSession().getUserId()) {
                            users.add(user);
                        }
                    }
                    return List.copyOf(users);
                });
    }

    public CompletableFuture<PrivateMessage> sendMessage(long receiverId, String content) {
        requireAvailable();
        if (receiverId <= 0 || receiverId == context.getClientSession().getUserId()) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Select a valid recipient."));
        }
        if (content == null || content.isBlank()) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("A message cannot be empty."));
        }
        String safeContent = content.trim();
        if (safeContent.length() > MAX_MESSAGE_LENGTH) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("A message cannot exceed 5000 characters."));
        }
        ObjectNode payload = mapper.createObjectNode();
        payload.put("receiverId", receiverId);
        payload.put("content", safeContent);
        return connection.sendRequest("PRIVATE_SEND", payload)
                .thenApply(response -> parseMessage(ServerResponseSupport.requireData(response)));
    }

    public CompletableFuture<Boolean> markAsRead(long messageId) {
        requireAvailable();
        if (messageId <= 0) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Message identifier must be positive."));
        }
        ObjectNode payload = mapper.createObjectNode();
        payload.put("messageId", messageId);
        return connection.sendRequest("PRIVATE_MARK_READ", payload)
                .thenApply(response -> ServerResponseSupport.requireData(response)
                        .path("updated").asBoolean(false));
    }

    /** Fetches and acknowledges messages queued while this user was offline. */
    public CompletableFuture<List<PrivateMessage>> acknowledgePendingDelivery() {
        requireAvailable();
        return connection.sendRequest("PRIVATE_PENDING_DELIVERY", mapper.createObjectNode())
                .thenApply(response -> parseMessages(requireArray(response)));
    }

    private void requireAvailable() {
        if (!context.getClientSession().isAuthenticated()) {
            throw new IllegalStateException("Authentication is required for private messaging.");
        }
        if (!connection.isConnected()) {
            throw new IllegalStateException("The CampusServer connection is not available.");
        }
    }

    private JsonNode requireArray(NetworkResponse response) {
        JsonNode data = ServerResponseSupport.requireData(response);
        if (!data.isArray()) {
            throw new IllegalStateException("CampusServer returned an invalid messaging response.");
        }
        return data;
    }

    private List<PrivateConversationSummary> parseConversationSummaries(JsonNode array) {
        List<PrivateConversationSummary> summaries = new ArrayList<>();
        for (JsonNode node : array) {
            User otherUser = UserMapper.fromJson(node.get("otherUser"));
            PrivateMessage lastMessage = parseMessage(node.get("lastMessage"));
            long unreadCount = node.path("unreadCount").asLong(-1);
            String activity = requiredText(node, "lastActivityAt");
            summaries.add(new PrivateConversationSummary(otherUser, lastMessage, unreadCount, activity));
        }
        return List.copyOf(summaries);
    }

    private List<PrivateMessage> parseMessages(JsonNode array) {
        List<PrivateMessage> messages = new ArrayList<>();
        for (JsonNode node : array) messages.add(parseMessage(node));
        return List.copyOf(messages);
    }

    private PrivateMessage parseMessage(JsonNode node) {
        if (node == null || !node.isObject()) {
            throw new IllegalStateException("CampusServer returned an invalid private message.");
        }
        return new PrivateMessage(requiredLong(node, "messageId"),
                requiredLong(node, "senderId"), requiredLong(node, "receiverId"),
                requiredText(node, "content"), requiredText(node, "sentAt"),
                optionalText(node, "deliveredAt"), optionalText(node, "readAt"));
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
