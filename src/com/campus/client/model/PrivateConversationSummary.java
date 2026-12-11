package com.campus.client.model;


/** Summary row used by the recent-conversations list. */
public final class PrivateConversationSummary {

    private final User otherUser;
    private final PrivateMessage lastMessage;
    private final long unreadCount;
    private final String lastActivityAt;

    public PrivateConversationSummary(User otherUser, PrivateMessage lastMessage,
                                      long unreadCount, String lastActivityAt) {
        if (otherUser == null || lastMessage == null || unreadCount < 0
                || lastActivityAt == null || lastActivityAt.isBlank()) {
            throw new IllegalArgumentException("The server returned an invalid conversation summary.");
        }
        this.otherUser = otherUser;
        this.lastMessage = lastMessage;
        this.unreadCount = unreadCount;
        this.lastActivityAt = lastActivityAt;
    }

    public User getOtherUser() { return otherUser; }
    public PrivateMessage getLastMessage() { return lastMessage; }
    public long getUnreadCount() { return unreadCount; }
    public String getLastActivityAt() { return lastActivityAt; }
}
