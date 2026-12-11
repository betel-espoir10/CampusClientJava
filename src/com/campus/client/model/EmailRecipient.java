package com.campus.client.model;

/** Per-user mailbox state for an internally delivered email. */
public final class EmailRecipient {
    private final long recipientId;
    private final InternalEmail email;
    private final long userId;
    private final String receivedAt;
    private final String readAt;
    private final String archivedAt;

    public EmailRecipient(long recipientId, InternalEmail email, long userId,
                          String receivedAt, String readAt, String archivedAt) {
        if (recipientId <= 0 || email == null || userId <= 0
                || receivedAt == null || receivedAt.isBlank()) {
            throw new IllegalArgumentException("The server returned an incomplete mailbox entry.");
        }
        this.recipientId = recipientId;
        this.email = email;
        this.userId = userId;
        this.receivedAt = receivedAt;
        this.readAt = emptyToNull(readAt);
        this.archivedAt = emptyToNull(archivedAt);
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    public long getRecipientId() { return recipientId; }
    public InternalEmail getEmail() { return email; }
    public long getUserId() { return userId; }
    public String getReceivedAt() { return receivedAt; }
    public String getReadAt() { return readAt; }
    public String getArchivedAt() { return archivedAt; }
    public boolean isRead() { return readAt != null; }
    public boolean isArchived() { return archivedAt != null; }
}
