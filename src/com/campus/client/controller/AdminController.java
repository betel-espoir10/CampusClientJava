package com.campus.client.controller;

import com.campus.client.model.User;
import com.campus.client.model.UserSessionInfo;
import com.campus.client.model.enums.RoleName;
import com.campus.client.service.AdminService;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class AdminController {
    private final AdminService service;
    public AdminController(AdminService service) { if (service == null) throw new IllegalArgumentException("AdminService is required."); this.service = service; }
    public CompletableFuture<List<User>> search(String query, RoleName role, Boolean active) { return service.searchUsers(query, role, active, 100, 0); }
    public CompletableFuture<User> create(RoleName role, String name, String username, String email, char[] password) { return service.createUser(role, name, username, email, password); }
    public CompletableFuture<User> updateRole(long id, RoleName role) { return service.updateRole(id, role); }
    public CompletableFuture<User> updateProfile(long id, String name, String email) { return service.updateProfile(id, name, email); }
    public CompletableFuture<Boolean> setActive(long id, boolean active) { return service.setActive(id, active); }
    public CompletableFuture<List<UserSessionInfo>> sessions(long id) { return service.listSessions(id); }
    public CompletableFuture<Boolean> expireSession(long id) { return service.expireSession(id); }
}
