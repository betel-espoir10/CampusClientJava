package com.campus.client.model;

public record GroupMember(long membershipId, long userId, String fullName,
                          String username, String accountRole, long groupId,
                          String membershipRole, String status) {
    public GroupMember {
        if (membershipId <= 0 || userId <= 0 || groupId <= 0 ||
                username == null || membershipRole == null || status == null)
            throw new IllegalArgumentException("Invalid group membership.");
    }
    @Override public String toString() {
        return fullName + "  ·  @" + username + "  ·  " + membershipRole + " (" + status + ")";
    }
}
