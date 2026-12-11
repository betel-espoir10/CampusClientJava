package com.campus.client.service;

import com.campus.client.core.AppContext;
import com.campus.client.model.User;
import com.campus.client.model.UserSessionInfo;
import com.campus.client.model.enums.RoleName;
import com.campus.client.network.CampusServerConnection;
import com.campus.client.protocol.NetworkResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Client API for server-authorized account and session administration. */
public final class AdminService {
    private final CampusServerConnection connection;
    private final AppContext context;
    private final ObjectMapper mapper;

    public AdminService(CampusServerConnection connection, AppContext context, ObjectMapper mapper) {
        if (connection == null || context == null || mapper == null) throw new IllegalArgumentException("Admin service dependencies are required.");
        this.connection = connection; this.context = context; this.mapper = mapper;
    }

    public CompletableFuture<List<User>> searchUsers(String query, RoleName role, Boolean active, int limit, int offset) {
        requireAdmin();
        ObjectNode p = mapper.createObjectNode().put("query", query == null ? "" : query).put("limit", limit).put("offset", offset);
        if (role != null) p.put("role", role.name());
        if (active != null) p.put("active", active);
        return connection.sendRequest("ADMIN_SEARCH_USERS", p).thenApply(r -> {
            JsonNode data = ServerResponseSupport.requireData(r); List<User> result = new ArrayList<>();
            if (!data.isArray()) throw new IllegalStateException("Invalid user search response.");
            data.forEach(n -> result.add(UserMapper.fromJson(n))); return List.copyOf(result);
        });
    }

    public CompletableFuture<User> createUser(RoleName role, String fullName, String username, String email, char[] password) {
        requireAdmin(); ObjectNode p = mapper.createObjectNode().put("role", role.name()).put("fullName", fullName.trim()).put("username", username.trim()).put("email", email.trim()).put("password", new String(password));
        return connection.sendRequest("ADMIN_CREATE_USER", p).thenApply(r -> UserMapper.fromJson(ServerResponseSupport.requireData(r)));
    }

    public CompletableFuture<User> updateProfile(long userId, String fullName, String email) {
        requireAdmin(); ObjectNode p = mapper.createObjectNode().put("targetUserId", userId)
                .put("fullName", fullName == null ? "" : fullName.trim())
                .put("email", email == null ? "" : email.trim());
        return connection.sendRequest("USER_UPDATE_PROFILE", p)
                .thenApply(r -> UserMapper.fromJson(ServerResponseSupport.requireData(r)));
    }

    public CompletableFuture<User> updateRole(long userId, RoleName role) {
        requireAdmin(); ObjectNode p = mapper.createObjectNode().put("targetUserId", userId).put("role", role.name());
        return connection.sendRequest("ADMIN_UPDATE_USER_ROLE", p).thenApply(r -> UserMapper.fromJson(ServerResponseSupport.requireData(r)));
    }

    public CompletableFuture<Boolean> setActive(long userId, boolean active) {
        requireAdmin(); ObjectNode p = mapper.createObjectNode().put("targetUserId", userId);
        return connection.sendRequest(active ? "ADMIN_ACTIVATE_USER" : "ADMIN_DEACTIVATE_USER", p)
                .thenApply(r -> ServerResponseSupport.requireData(r).path("updated").asBoolean(false));
    }

    public CompletableFuture<List<UserSessionInfo>> listSessions(long userId) {
        requireAdmin(); ObjectNode p = mapper.createObjectNode().put("targetUserId", userId);
        return connection.sendRequest("ADMIN_LIST_USER_SESSIONS", p).thenApply(r -> {
            JsonNode data = ServerResponseSupport.requireData(r); List<UserSessionInfo> result = new ArrayList<>();
            if (!data.isArray()) throw new IllegalStateException("Invalid session listing response.");
            data.forEach(n -> result.add(new UserSessionInfo(n.path("sessionId").asLong(), n.path("userId").asLong(), n.path("username").asText(), n.path("loginTime").asText(), n.path("logoutTime").asText(""), n.path("lastActivity").asText(), n.path("status").asText())));
            return List.copyOf(result);
        });
    }

    public CompletableFuture<Boolean> expireSession(long sessionId) {
        requireAdmin(); ObjectNode p = mapper.createObjectNode().put("sessionId", sessionId);
        return connection.sendRequest("ADMIN_EXPIRE_SESSION", p).thenApply(r -> ServerResponseSupport.requireData(r).path("updated").asBoolean(false));
    }

    private void requireAdmin() {
        if (!context.getClientSession().isAuthenticated()) throw new IllegalStateException("Authentication is required.");
        if (context.getClientSession().getUser().getRole() != RoleName.ADMINISTRATOR) throw new IllegalStateException("Administrator privileges are required.");
        if (!connection.isConnected()) throw new IllegalStateException("CampusServer connection is unavailable.");
    }
}
