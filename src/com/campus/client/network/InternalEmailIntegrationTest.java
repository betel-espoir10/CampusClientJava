package com.campus.client.network;

import com.campus.client.config.ClientConfig;
import com.campus.client.controller.AuthController;
import com.campus.client.controller.InternalEmailController;
import com.campus.client.core.AppContext;
import com.campus.client.model.EmailRecipient;
import com.campus.client.model.InternalEmail;
import com.campus.client.model.User;
import com.campus.client.service.AuthService;
import com.campus.client.service.InternalEmailService;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** Live TLS integration test for the CampusClient internal-email API. */
public final class InternalEmailIntegrationTest {
    private InternalEmailIntegrationTest() { }

    public static void main(String[] args) {
        String username = System.getenv("CAMPUS_TEST_USERNAME");
        String password = System.getenv("CAMPUS_TEST_PASSWORD");
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("Set CAMPUS_TEST_USERNAME and CAMPUS_TEST_PASSWORD.");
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
        InternalEmailController email = new InternalEmailController(
                new InternalEmailService(connection, context, mapper));

        try {
            connection.connect();
            User current = auth.login(username, password.toCharArray()).get(20, TimeUnit.SECONDS);
            System.out.println("[PASS] AUTH_LOGIN: " + current.getUsername());

            List<User> activeUsers = email.getActiveUsers().get(20, TimeUnit.SECONDS);
            if (activeUsers.stream().anyMatch(user -> user.getUserId() == current.getUserId())) {
                throw new AssertionError("The authenticated user must not appear as a recipient option.");
            }
            System.out.println("[PASS] USER_LIST_ACTIVE: " + activeUsers.size() + " eligible recipient(s).");

            List<EmailRecipient> inbox = email.getInbox(false).get(20, TimeUnit.SECONDS);
            List<EmailRecipient> unread = email.getUnread().get(20, TimeUnit.SECONDS);
            List<EmailRecipient> archivedFolder = email.getArchived().get(20, TimeUnit.SECONDS);
            List<InternalEmail> sent = email.getSent().get(20, TimeUnit.SECONDS);
            long unreadCount = email.countUnread().get(20, TimeUnit.SECONDS);
            if (inbox.stream().anyMatch(item -> item.getUserId() != current.getUserId())) {
                throw new AssertionError("Inbox returned an email-recipient record belonging to another user.");
            }
            if (unread.stream().anyMatch(item -> item.getUserId() != current.getUserId()
                    || item.isRead() || item.isArchived())) {
                throw new AssertionError("Unread list contains an invalid mailbox entry.");
            }
            if (unreadCount != unread.size()) {
                throw new AssertionError("Unread count does not match the unread list.");
            }
            if (sent.stream().anyMatch(item -> item.getSenderId() != current.getUserId())) {
                throw new AssertionError("Sent folder contains an email from another sender.");
            }
            System.out.println("[PASS] EMAIL_INBOX: " + inbox.size() + " item(s).");
            System.out.println("[PASS] EMAIL_UNREAD / EMAIL_COUNT_UNREAD: " + unreadCount + " unread.");
            if (archivedFolder.stream().anyMatch(item -> item.getUserId() != current.getUserId() || !item.isArchived())) {
                throw new AssertionError("Archived folder contains a non-archived or foreign mailbox entry.");
            }
            System.out.println("[PASS] EMAIL_ARCHIVED: " + archivedFolder.size() + " archived item(s).");
            System.out.println("[PASS] EMAIL_SENT: " + sent.size() + " item(s).");

            // Optional write test: only sends when an explicit other-user ID is configured.
            String recipientValue = System.getenv("CAMPUS_TEST_EMAIL_RECIPIENT_ID");
            if (recipientValue != null && !recipientValue.isBlank()) {
                long recipientId = Long.parseLong(recipientValue.trim());
                if (activeUsers.stream().noneMatch(user -> user.getUserId() == recipientId)) {
                    throw new IllegalArgumentException(
                            "CAMPUS_TEST_EMAIL_RECIPIENT_ID must identify another active user.");
                }
                String marker = "CampusClient internal email integration test";
                InternalEmail created = email.send(List.of(recipientId), marker,
                        "Automated test message. Please ignore.").get(20, TimeUnit.SECONDS);
                if (created.getSenderId() != current.getUserId()
                        || !created.getSubject().equals(marker)) {
                    throw new AssertionError("EMAIL_SEND returned an unexpected email.");
                }
                List<InternalEmail> refreshedSent = email.getSent().get(20, TimeUnit.SECONDS);
                if (refreshedSent.stream().noneMatch(item -> item.getEmailId() == created.getEmailId())) {
                    throw new AssertionError("The newly sent email is missing from the sent folder.");
                }
                System.out.println("[PASS] EMAIL_SEND: email " + created.getEmailId()
                        + " sent to configured recipient.");
            } else {
                System.out.println("[INFO] EMAIL_SEND mutation skipped; set CAMPUS_TEST_EMAIL_RECIPIENT_ID explicitly to enable it.");
            }

            if (Boolean.parseBoolean(System.getenv().getOrDefault("CAMPUS_TEST_EMAIL_MARK_READ", "false"))
                    && !unread.isEmpty()) {
                long recipientRecordId = unread.get(0).getRecipientId();
                boolean updated = email.markAsRead(recipientRecordId).get(20, TimeUnit.SECONDS);
                if (!updated) throw new AssertionError("EMAIL_MARK_READ did not update the selected unread email.");
                System.out.println("[PASS] EMAIL_MARK_READ: recipient record " + recipientRecordId + ".");
            } else {
                System.out.println("[INFO] EMAIL_MARK_READ mutation skipped; set CAMPUS_TEST_EMAIL_MARK_READ=true to enable it.");
            }

            if (Boolean.parseBoolean(System.getenv().getOrDefault("CAMPUS_TEST_EMAIL_ARCHIVE", "false"))
                    && !inbox.isEmpty()) {
                long recipientRecordId = inbox.get(0).getRecipientId();
                boolean updated = email.archive(recipientRecordId).get(20, TimeUnit.SECONDS);
                if (!updated) throw new AssertionError("EMAIL_ARCHIVE did not update the selected inbox entry.");
                List<EmailRecipient> archived = email.getInbox(true).get(20, TimeUnit.SECONDS);
                if (archived.stream().noneMatch(item -> item.getRecipientId() == recipientRecordId
                        && item.isArchived())) {
                    throw new AssertionError("Archived email was not returned by the full mailbox.");
                }
                System.out.println("[PASS] EMAIL_ARCHIVE: recipient record " + recipientRecordId + ".");
            } else {
                System.out.println("[INFO] EMAIL_ARCHIVE mutation skipped; set CAMPUS_TEST_EMAIL_ARCHIVE=true to enable it.");
            }

            boolean loggedOut = auth.logout().get(20, TimeUnit.SECONDS);
            if (!loggedOut || context.getClientSession().isAuthenticated()) {
                throw new AssertionError("AUTH_LOGOUT did not clear the client session.");
            }
            System.out.println("[PASS] AUTH_LOGOUT.");
            System.out.println("ALL INTERNAL EMAIL CLIENT INTEGRATION TESTS PASSED.");
        } catch (Exception exception) {
            System.err.println("[FAIL] Internal email client integration test failed.");
            exception.printStackTrace();
            throw new IllegalStateException("Internal email integration test failed.", exception);
        } finally {
            connection.close();
        }
    }
}
