package com.campus.client.controller;

import com.campus.client.model.EmailRecipient;
import com.campus.client.model.InternalEmail;
import com.campus.client.model.User;
import com.campus.client.service.InternalEmailService;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Coordinates internal email actions initiated by the Swing presentation. */
public final class InternalEmailController {
    private final InternalEmailService service;

    public InternalEmailController(InternalEmailService service) {
        if (service == null) throw new IllegalArgumentException("InternalEmailService is required.");
        this.service = service;
    }

    public CompletableFuture<List<EmailRecipient>> getInbox(boolean includeArchived) {
        return service.getInbox(includeArchived);
    }
    public CompletableFuture<List<EmailRecipient>> getUnread() { return service.getUnread(); }
    public CompletableFuture<List<EmailRecipient>> getArchived() { return service.getArchived(); }
    public CompletableFuture<List<InternalEmail>> getSent() { return service.getSent(); }
    public CompletableFuture<Long> countUnread() { return service.countUnread(); }
    public CompletableFuture<Boolean> markAsRead(long recipientId) { return service.markAsRead(recipientId); }
    public CompletableFuture<Boolean> archive(long recipientId) { return service.archive(recipientId); }
    public CompletableFuture<InternalEmail> send(List<Long> recipientIds, String subject, String body) {
        return service.send(recipientIds, subject, body);
    }
    public CompletableFuture<List<User>> getActiveUsers() { return service.getActiveUsers(); }
}
