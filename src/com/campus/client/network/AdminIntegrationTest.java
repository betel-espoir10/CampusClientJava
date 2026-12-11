package com.campus.client.network;

import com.campus.client.config.ClientConfig;
import com.campus.client.controller.AuthController;
import com.campus.client.controller.AdminController;
import com.campus.client.core.AppContext;
import com.campus.client.model.User;
import com.campus.client.model.UserSessionInfo;
import com.campus.client.model.enums.RoleName;
import com.campus.client.service.AuthService;
import com.campus.client.service.AdminService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Live TLS integration test for administrator search and session management. */
public final class AdminIntegrationTest {
    private AdminIntegrationTest() { }
    public static void main(String[] args) {
        String username = System.getenv("CAMPUS_TEST_USERNAME"), password = System.getenv("CAMPUS_TEST_PASSWORD");
        if (username == null || username.isBlank() || password == null || password.isBlank()) throw new IllegalStateException("Set CAMPUS_TEST_USERNAME and CAMPUS_TEST_PASSWORD.");
        ClientConfig config = ClientConfig.fromEnvironment(); AppContext context = new AppContext(config); ObjectMapper mapper = new ObjectMapper();
        CampusServerConnection connection = new CampusServerConnection(config, context, mapper, new ConnectionListener() { @Override public void onError(Throwable error) { System.err.println("[NETWORK ERROR] " + error.getMessage()); } });
        AuthController auth = new AuthController(new AuthService(connection, context, mapper)); AdminController admin = new AdminController(new AdminService(connection, context, mapper));
        try {
            connection.connect(); User current = auth.login(username, password.toCharArray()).get(20, TimeUnit.SECONDS);
            if (current.getRole() != RoleName.ADMINISTRATOR) throw new IllegalStateException("CAMPUS_TEST_USERNAME must be an ADMINISTRATOR account.");
            System.out.println("[PASS] AUTH_LOGIN administrator: " + current.getUsername());
            List<User> users = admin.search("", null, null).get(20, TimeUnit.SECONDS);
            if (users.stream().noneMatch(u -> u.getUserId() == current.getUserId())) throw new AssertionError("Administrator search omitted the current account.");
            System.out.println("[PASS] ADMIN_SEARCH_USERS: " + users.size() + " account(s).");
            long targetId = current.getUserId(); String targetValue = System.getenv("CAMPUS_TEST_ADMIN_TARGET_USER_ID");
            if (targetValue != null && !targetValue.isBlank()) targetId = Long.parseLong(targetValue.trim());
            final long selectedTargetId = targetId;
            List<UserSessionInfo> sessions = admin.sessions(selectedTargetId).get(20, TimeUnit.SECONDS);
            if (sessions.stream().anyMatch(s -> s.userId() != selectedTargetId)) throw new AssertionError("Session listing returned a session for another user.");
            System.out.println("[PASS] ADMIN_LIST_USER_SESSIONS: " + sessions.size() + " session(s) for user " + selectedTargetId + ".");
            boolean loggedOut = auth.logout().get(20, TimeUnit.SECONDS); if (!loggedOut || context.getClientSession().isAuthenticated()) throw new AssertionError("AUTH_LOGOUT did not clear the session.");
            System.out.println("[PASS] AUTH_LOGOUT."); System.out.println("ALL ADMIN CLIENT INTEGRATION TESTS PASSED.");
        } catch (Exception e) { e.printStackTrace(); throw new IllegalStateException("Admin integration test failed.", e); }
        finally { connection.close(); }
    }
}
