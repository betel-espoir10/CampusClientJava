package com.campus.client.network;


import com.campus.client.config.ClientConfig;
import com.campus.client.controller.AuthController;
import com.campus.client.controller.UserController;
import com.campus.client.core.AppContext;
import com.campus.client.model.User;
import com.campus.client.service.AuthService;
import com.campus.client.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.concurrent.TimeUnit;

/**
 * Live integration test for AUTH_LOGIN, USER_GET_PROFILE and AUTH_LOGOUT.
 *
 * Required environment variables:
 * CAMPUS_TEST_USERNAME and CAMPUS_TEST_PASSWORD.
 */
public final class AuthenticationIntegrationTest {

    private AuthenticationIntegrationTest() { }

    public static void main(String[] args) {
        String username = System.getenv("CAMPUS_TEST_USERNAME");
        String password = System.getenv("CAMPUS_TEST_PASSWORD");
        if (username == null || username.isBlank()
                || password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Set CAMPUS_TEST_USERNAME and CAMPUS_TEST_PASSWORD in this run configuration.");
        }

        ClientConfig config = ClientConfig.fromEnvironment();
        AppContext context = new AppContext(config);
        ObjectMapper mapper = new ObjectMapper();

        CampusServerConnection connection = new CampusServerConnection(
                config, context, mapper, new ConnectionListener() {
            @Override
            public void onError(Throwable error) {
                System.err.println("[NETWORK ERROR] " + error.getMessage());
            }
        });

        AuthController auth = new AuthController(new AuthService(connection, context, mapper));
        UserController users = new UserController(new UserService(connection, context, mapper));

        try {
            connection.connect();
            User loggedIn = auth.login(username, password.toCharArray())
                    .get(20, TimeUnit.SECONDS);
            if (!context.getClientSession().isAuthenticated()) {
                throw new AssertionError("Client session was not established.");
            }
            System.out.println("[PASS] AUTH_LOGIN: " + loggedIn.getUsername()
                    + " / " + loggedIn.getRole());

            User profile = users.getProfile().get(20, TimeUnit.SECONDS);
            if (profile.getUserId() != loggedIn.getUserId()) {
                throw new AssertionError("USER_GET_PROFILE returned another user.");
            }
            System.out.println("[PASS] USER_GET_PROFILE: " + profile.getFullName());

            // Re-submit the current values to verify the update endpoint without changing account details.
            User updated = users.updateProfile(
                            profile.getFullName(), profile.getEmail())
                    .get(20, TimeUnit.SECONDS);
            if (updated.getUserId() != profile.getUserId()
                    || !updated.getFullName().equals(profile.getFullName())
                    || !updated.getEmail().equals(profile.getEmail())) {
                throw new AssertionError("USER_UPDATE_PROFILE returned unexpected user data.");
            }
            System.out.println("[PASS] USER_UPDATE_PROFILE: current profile values accepted.");

            boolean loggedOut = auth.logout().get(20, TimeUnit.SECONDS);
            if (!loggedOut || context.getClientSession().isAuthenticated()) {
                throw new AssertionError("AUTH_LOGOUT did not clear the local session.");
            }
            System.out.println("[PASS] AUTH_LOGOUT: server and client sessions cleared.");
            System.out.println("ALL AUTHENTICATION INTEGRATION TESTS PASSED.");

        } catch (Exception exception) {
            System.err.println("[FAIL] Authentication integration test failed.");
            exception.printStackTrace();
        } finally {
            connection.close();
        }
    }
}
