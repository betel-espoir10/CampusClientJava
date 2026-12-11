package com.campus.client.model;

/** Safe administrative view of a user's session metadata. */
public record UserSessionInfo(long sessionId, long userId, String username,
                              String loginTime, String logoutTime,
                              String lastActivity, String status) { }
