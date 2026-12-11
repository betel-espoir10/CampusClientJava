package com.campus.client.model;

public record GroupConversationSummary(long groupId, long createdByUserId,
                                       String groupName, String description, String visibility, String createdAt,
                                       String membershipRole, GroupMessage lastMessage, long unreadCount) {
    public GroupConversationSummary {
        if (groupId <= 0 || createdByUserId <= 0 || groupName == null ||
                groupName.isBlank() || visibility == null || membershipRole == null || unreadCount < 0)
            throw new IllegalArgumentException("Invalid group conversation summary.");
    }
}
