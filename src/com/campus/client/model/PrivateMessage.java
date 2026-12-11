package com.campus.client.model;


/** Immutable client-side representation of a private message. */
public final class PrivateMessage {

    private final long messageId;
    private final long senderId;
    private final long receiverId;
    private final String content;
    private final String sentAt;
    private final String deliveredAt;
    private final String readAt;

    public PrivateMessage(long messageId, long senderId, long receiverId,
                          String content, String sentAt,
                          String deliveredAt, String readAt) {
        if (messageId <= 0 || senderId <= 0 || receiverId <= 0 || senderId == receiverId
                || content == null || content.isBlank() || sentAt == null || sentAt.isBlank()) {
            throw new IllegalArgumentException("The server returned an incomplete private message.");
        }
        this.messageId = messageId;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.content = content;
        this.sentAt = sentAt;
        this.deliveredAt = emptyToNull(deliveredAt);
        this.readAt = emptyToNull(readAt);
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    public long getMessageId() { return messageId; }
    public long getSenderId() { return senderId; }
    public long getReceiverId() { return receiverId; }
    public String getContent() { return content; }
    public String getSentAt() { return sentAt; }
    public String getDeliveredAt() { return deliveredAt; }
    public String getReadAt() { return readAt; }
    public boolean isRead() { return readAt != null; }
}
