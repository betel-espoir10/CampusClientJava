package com.campus.client.controller;


import com.campus.client.model.PrivateConversationSummary;
import com.campus.client.model.PrivateMessage;
import com.campus.client.model.User;
import com.campus.client.service.PrivateMessagingService;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Coordinates private messaging actions initiated by the Swing presentation. */
public final class PrivateMessagingController {

    private final PrivateMessagingService service;

    public PrivateMessagingController(PrivateMessagingService service) {
        if (service == null) throw new IllegalArgumentException("PrivateMessagingService is required.");
        this.service = service;
    }

    public CompletableFuture<List<PrivateConversationSummary>> getRecentConversations() {
        return service.getRecentConversations();
    }
    public CompletableFuture<List<PrivateMessage>> getConversation(long otherUserId) {
        return service.getConversation(otherUserId);
    }
    public CompletableFuture<List<User>> getActiveUsers() { return service.getActiveUsers(); }
    public CompletableFuture<PrivateMessage> sendMessage(long receiverId, String content) {
        return service.sendMessage(receiverId, content);
    }
    public CompletableFuture<Boolean> markAsRead(long messageId) { return service.markAsRead(messageId); }
    public CompletableFuture<List<PrivateMessage>> acknowledgePendingDelivery() {
        return service.acknowledgePendingDelivery();
    }
}
