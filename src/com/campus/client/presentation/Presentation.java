package com.campus.client.presentation;

import com.campus.client.controller.AuthController;
import com.campus.client.controller.PrivateMessagingController;
import com.campus.client.controller.GroupDiscussionController;
import com.campus.client.controller.InternalEmailController;
import com.campus.client.controller.StudentRegistrationController;
import com.campus.client.controller.UserController;
import com.campus.client.controller.AdminController;
import com.campus.client.core.AppContext;
import com.campus.client.core.AppState;
import com.campus.client.model.User;
import com.campus.client.network.CampusServerConnection;
import com.campus.client.network.ConnectionListener;
import com.campus.client.presentation.frame.DashboardFrame;
import com.campus.client.presentation.frame.LoginFrame;
import com.campus.client.presentation.frame.RegistrationFrame;
import com.campus.client.service.AuthService;
import com.campus.client.service.AdminService;
import com.campus.client.service.PrivateMessagingService;
import com.campus.client.service.GroupDiscussionService;
import com.campus.client.service.InternalEmailService;
import com.campus.client.service.StudentRegistrationService;
import com.campus.client.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.swing.*;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;


// Builds application services and coordinates navigation between the main windows.

public final class Presentation {

    private final AppContext context;
    private final CampusServerConnection connection;
    private final AuthController authController;
    private final StudentRegistrationController registrationController;
    private final UserController userController;
    private final AdminController adminController;
    private final PrivateMessagingController privateMessagingController;
    private final GroupDiscussionController groupDiscussionController;
    private final InternalEmailController internalEmailController;
    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);

    private LoginFrame loginFrame;
    private RegistrationFrame registrationFrame;
    private DashboardFrame dashboardFrame;

    public Presentation(AppContext context) {
        if (context == null) {
            throw new IllegalArgumentException("AppContext is required.");
        }

        this.context = context;
        ObjectMapper mapper = new ObjectMapper();

        this.connection = new CampusServerConnection(
                context.getClientConfig(),
                context,
                mapper,
                new ClientConnectionListener());

        this.authController = new AuthController(
                new AuthService(connection, context, mapper));

        this.registrationController = new StudentRegistrationController(
                new StudentRegistrationService(connection, mapper));

        this.userController = new UserController(
                new UserService(connection, context, mapper));

        this.privateMessagingController = new PrivateMessagingController(
                new PrivateMessagingService(connection, context, mapper));

        this.groupDiscussionController = new GroupDiscussionController(
                new GroupDiscussionService(connection, context, mapper));

        this.internalEmailController = new InternalEmailController(
                new InternalEmailService(connection, context, mapper));

        this.adminController = new AdminController(
                new AdminService(connection, context, mapper));
    }

    // Opens the login screen immediately and establishes TLS in the background.
    public void start() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Presentation.start must run on the Swing EDT.");
        }
        showLogin("Connecting securely to CampusServer...", false);

        CompletableFuture.runAsync(() -> {
            try {
                connection.connect();
            } catch (IOException exception) {
                SwingUtilities.invokeLater(() -> {
                    if (loginFrame != null && loginFrame.isDisplayable()) {
                        loginFrame.setConnectionState(false,
                                "Connection failed: " + safeMessage(exception));
                    }
                });
            }
        });
    }

    private void showLogin(String message, boolean connected) {
        disposeRegistration();
        disposeDashboard();

        if (loginFrame != null) {
            loginFrame.dispose();
        }

        loginFrame = new LoginFrame(
                authController,
                this::onLoginSucceeded,
                this::showRegistration,
                this::shutdown,
                context.getThemeConfig());

        loginFrame.setConnectionState(connected, message);
        loginFrame.setVisible(true);
    }

    private void showRegistration() {
        if (!connection.isConnected()) {
            if (loginFrame != null) {
                loginFrame.setConnectionState(false,
                        "The secure server connection is not available.");
            }
            return;
        }

        if (loginFrame != null) {
            loginFrame.setVisible(false);
        }

        disposeRegistration();
        registrationFrame = new RegistrationFrame(
                registrationController,
                this::onRegistrationSucceeded,
                this::returnToLogin,
                this::shutdown,
                context.getThemeConfig());
        registrationFrame.setVisible(true);
    }

    private void onRegistrationSucceeded(User registeredUser) {
        disposeRegistration();
        if (loginFrame != null) {
            loginFrame.setVisible(true);
            loginFrame.setConnectionState(connection.isConnected(),
                    "Account created successfully. You can now sign in.");
        } else {
            showLogin("Account created successfully. You can now sign in.",
                    connection.isConnected());
        }
    }

    private void returnToLogin() {
        disposeRegistration();
        if (loginFrame != null) {
            loginFrame.setVisible(true);
            loginFrame.setConnectionState(connection.isConnected(),
                    connection.isConnected()
                            ? "Ready to sign in."
                            : "Server connection is unavailable.");
        } else {
            showLogin("Ready to sign in.", connection.isConnected());
        }
    }

    private void onLoginSucceeded(User user) {
        if (loginFrame != null) {
            loginFrame.dispose();
            loginFrame = null;
        }

        dashboardFrame = new DashboardFrame(
                user,
                userController,
                authController,
                privateMessagingController,
                groupDiscussionController,
                internalEmailController,
                adminController,
                this::onLogoutCompleted,
                this::shutdown,
                context.getThemeConfig());
        dashboardFrame.setVisible(true);
        refreshDashboardProfile();
    }

    private void refreshDashboardProfile() {
        userController.getProfile().whenComplete((user, error) ->
                SwingUtilities.invokeLater(() -> {
                    if (dashboardFrame == null || !dashboardFrame.isDisplayable()) {
                        return;
                    }
                    if (error == null) {
                        dashboardFrame.updateUser(user);
                    } else {
                        dashboardFrame.showStatus(
                                "Profile could not be refreshed: " + safeMessage(error));
                    }
                }));
    }

    private void onLogoutCompleted(boolean loggedOut, Throwable error) {
        if (error != null) {
            if (dashboardFrame != null) {
                dashboardFrame.setBusy(false);
                dashboardFrame.showStatus("Logout failed: " + safeMessage(error));
            }
            return;
        }

        if (dashboardFrame != null) {
            dashboardFrame.dispose();
            dashboardFrame = null;
        }

        if (loggedOut) {
            showLogin("You have signed out successfully.", connection.isConnected());
        } else {
            showLogin("Your local session has been cleared. Reconnect to continue.",
                    connection.isConnected());
        }
    }

    private void handleConnectionLost(String reason) {
        if (shuttingDown.get()) {
            return;
        }

        context.getClientSession().clear();
        if (context.getAppState() != AppState.CLOSED) {
            context.setAppState(AppState.DISCONNECTED);
        }

        SwingUtilities.invokeLater(() -> {
            if (shuttingDown.get()) {
                return;
            }
            if (dashboardFrame != null) {
                dashboardFrame.dispose();
                dashboardFrame = null;
            }
            if (registrationFrame != null) {
                registrationFrame.dispose();
                registrationFrame = null;
            }
            if (loginFrame == null || !loginFrame.isDisplayable()) {
                showLogin("Connection lost: " + reason, false);
            } else {
                loginFrame.setVisible(true);
                loginFrame.setConnectionState(false, "Connection lost: " + reason);
            }
        });
    }

    public void shutdown() {
        if (!shuttingDown.compareAndSet(false, true)) {
            return;
        }
        context.getClientSession().clear();
        try {
            connection.close();
        } finally {
            context.setAppState(AppState.CLOSED);
            if (loginFrame != null) loginFrame.dispose();
            if (registrationFrame != null) registrationFrame.dispose();
            if (dashboardFrame != null) dashboardFrame.dispose();
        }
    }

    private void disposeRegistration() {
        if (registrationFrame != null) {
            registrationFrame.dispose();
            registrationFrame = null;
        }
    }

    private void disposeDashboard() {
        if (dashboardFrame != null) {
            dashboardFrame.dispose();
            dashboardFrame = null;
        }
    }

    private static String safeMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.isBlank()
                ? current.getClass().getSimpleName()
                : message;
    }

    private final class ClientConnectionListener implements ConnectionListener {
        @Override
        public void onConnected() {
            SwingUtilities.invokeLater(() -> {
                if (!shuttingDown.get() && loginFrame != null
                        && loginFrame.isDisplayable()) {
                    loginFrame.setConnectionState(true,
                            "Secure TLS 1.3 connection established.");
                }
            });
        }

        @Override
        public void onDisconnected(String reason) {
            if (!shuttingDown.get()) {
                handleConnectionLost(reason);
            }
        }

        @Override
        public void onError(Throwable error) {
            SwingUtilities.invokeLater(() -> {
                if (!shuttingDown.get() && loginFrame != null
                        && loginFrame.isDisplayable()
                        && !connection.isConnected()) {
                    loginFrame.setConnectionState(false,
                            "Network error: " + safeMessage(error));
                }
            });
        }
    }
}
