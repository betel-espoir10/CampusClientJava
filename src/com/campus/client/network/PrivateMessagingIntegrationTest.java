package com.campus.client.network;


import com.campus.client.config.ClientConfig;
import com.campus.client.controller.AuthController;
import com.campus.client.controller.PrivateMessagingController;
import com.campus.client.core.AppContext;
import com.campus.client.model.PrivateConversationSummary;
import com.campus.client.model.PrivateMessage;
import com.campus.client.model.User;
import com.campus.client.service.AuthService;
import com.campus.client.service.PrivateMessagingService;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** Live TLS integration test for the CampusClient private-messaging API. */

public final class PrivateMessagingIntegrationTest {

    private PrivateMessagingIntegrationTest() { }

    public static void main(String[] args) {
        String username = System.getenv("CAMPUS_TEST_USERNAME");
        String password = System.getenv("CAMPUS_TEST_PASSWORD");
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Set CAMPUS_TEST_USERNAME and CAMPUS_TEST_PASSWORD in this run configuration.");
        }

        ClientConfig config = ClientConfig.fromEnvironment();
        AppContext context = new AppContext(config);
        ObjectMapper mapper = new ObjectMapper();
        CampusServerConnection connection = new CampusServerConnection(
                config, context, mapper, new ConnectionListener() {
            @Override public void onError(Throwable error) {
                System.err.println("[NETWORK ERROR] " + error.getMessage());
            }
        });
        AuthController auth = new AuthController(new AuthService(connection, context, mapper));
        PrivateMessagingController messaging = new PrivateMessagingController(
                new PrivateMessagingService(connection, context, mapper));

        try {
            connection.connect();
            User currentUser = auth.login(username, password.toCharArray()).get(20, TimeUnit.SECONDS);
            System.out.println("[PASS] AUTH_LOGIN: " + currentUser.getUsername());

            List<PrivateMessage> pending = messaging.acknowledgePendingDelivery()
                    .get(20, TimeUnit.SECONDS);
            System.out.println("[PASS] PRIVATE_PENDING_DELIVERY: " + pending.size() + " pending message(s).");

            List<PrivateConversationSummary> conversations = messaging.getRecentConversations()
                    .get(20, TimeUnit.SECONDS);
            for (PrivateConversationSummary summary : conversations) {
                if (summary.getOtherUser().getUserId() == currentUser.getUserId()) {
                    throw new AssertionError("The current user appeared as their own conversation partner.");
                }
            }
            System.out.println("[PASS] PRIVATE_CONVERSATIONS: " + conversations.size() + " conversation(s).");

            List<User> activeUsers = messaging.getActiveUsers().get(20, TimeUnit.SECONDS);
            if (activeUsers.stream().anyMatch(user -> user.getUserId() == currentUser.getUserId())) {
                throw new AssertionError("USER_LIST_ACTIVE included the authenticated user.");
            }
            System.out.println("[PASS] USER_LIST_ACTIVE: " + activeUsers.size() + " other active user(s).");

            if (!conversations.isEmpty()) {
                long otherUserId = conversations.get(0).getOtherUser().getUserId();
                List<PrivateMessage> history = messaging.getConversation(otherUserId)
                        .get(20, TimeUnit.SECONDS);
                for (PrivateMessage message : history) {
                    boolean belongsToPair =
                            (message.getSenderId() == currentUser.getUserId()
                                    && message.getReceiverId() == otherUserId)
                                    || (message.getSenderId() == otherUserId
                                    && message.getReceiverId() == currentUser.getUserId());
                    if (!belongsToPair) throw new AssertionError("History contains a message from another conversation.");
                }
                System.out.println("[PASS] PRIVATE_CONVERSATION: " + history.size() + " message(s), chronological server response.");

                if (Boolean.parseBoolean(System.getenv().getOrDefault("CAMPUS_TEST_MARK_READ", "false"))) {
                    PrivateMessage unreadIncoming = history.stream()
                            .filter(message -> message.getSenderId() == otherUserId
                                    && message.getReceiverId() == currentUser.getUserId()
                                    && !message.isRead())
                            .findFirst().orElse(null);
                    if (unreadIncoming != null) {
                        boolean updated = messaging.markAsRead(unreadIncoming.getMessageId())
                                .get(20, TimeUnit.SECONDS);
                        if (!updated) throw new AssertionError("PRIVATE_MARK_READ did not update the unread message.");
                        System.out.println("[PASS] PRIVATE_MARK_READ: message " + unreadIncoming.getMessageId() + " marked as read.");
                    } else {
                        System.out.println("[INFO] PRIVATE_MARK_READ skipped; no unread incoming message was available.");
                    }
                } else {
                    System.out.println("[INFO] PRIVATE_MARK_READ mutation skipped; set CAMPUS_TEST_MARK_READ=true to enable it.");
                }
            } else {
                System.out.println("[INFO] No existing conversation; history retrieval was skipped.");
            }

            // Optional write test. Set CAMPUS_TEST_RECIPIENT_ID only when you intentionally
            // want this test account to send a visible test message to another active user.
            String recipientValue = System.getenv("CAMPUS_TEST_RECIPIENT_ID");
            if (recipientValue != null && !recipientValue.isBlank()) {
                long recipientId = Long.parseLong(recipientValue.trim());
                if (activeUsers.stream().noneMatch(user -> user.getUserId() == recipientId)) {
                    throw new IllegalArgumentException("CAMPUS_TEST_RECIPIENT_ID must identify another active user.");
                }
                String marker = "CampusClient private messaging integration test";
                PrivateMessage sent = messaging.sendMessage(recipientId, marker)
                        .get(20, TimeUnit.SECONDS);
                if (sent.getSenderId() != currentUser.getUserId()
                        || sent.getReceiverId() != recipientId
                        || !sent.getContent().equals(marker)) {
                    throw new AssertionError("PRIVATE_SEND returned an unexpected message.");
                }
                System.out.println("[PASS] PRIVATE_SEND: message " + sent.getMessageId() + " sent to configured recipient.");
            } else {
                System.out.println("[INFO] PRIVATE_SEND write test skipped; set CAMPUS_TEST_RECIPIENT_ID to enable it.");
            }

            boolean loggedOut = auth.logout().get(20, TimeUnit.SECONDS);
            if (!loggedOut || context.getClientSession().isAuthenticated()) {
                throw new AssertionError("AUTH_LOGOUT did not clear the client session.");
            }
            System.out.println("[PASS] AUTH_LOGOUT: client and server sessions cleared.");
            System.out.println("ALL PRIVATE MESSAGING CLIENT INTEGRATION TESTS PASSED.");
        } catch (Exception exception) {
            System.err.println("[FAIL] Private messaging client integration test failed.");
            exception.printStackTrace();
            throw new IllegalStateException("Private messaging integration test failed.", exception);
        } finally {
            connection.close();
        }
    }
}
