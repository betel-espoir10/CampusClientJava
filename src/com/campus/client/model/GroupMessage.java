package com.campus.client.model;

public record GroupMessage(long groupMessageId, long groupId, long senderId,
                           String content, String sentAt) {
    public GroupMessage {
        if (groupMessageId <= 0 || groupId <= 0 || senderId <= 0 ||
                content == null || content.isBlank() || sentAt == null || sentAt.isBlank())
            throw new IllegalArgumentException("Invalid group message returned by CampusServer.");
    }
}
