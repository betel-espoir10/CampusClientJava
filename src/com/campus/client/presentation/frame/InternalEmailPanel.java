package com.campus.client.presentation.frame;

import com.campus.client.config.ThemeConfig;
import com.campus.client.controller.InternalEmailController;
import com.campus.client.model.EmailRecipient;
import com.campus.client.model.InternalEmail;
import com.campus.client.model.User;
import com.campus.client.presentation.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongConsumer;

/** Two-pane internal mailbox with inbox, sent and archived folders. */
public final class InternalEmailPanel extends JPanel {
    private enum Folder { INBOX, SENT, ARCHIVED }

    private final InternalEmailController controller;
    private final User currentUser;
    private final ThemeConfig themeConfig;
    private final LongConsumer unreadCountListener;

    private final DefaultListModel<MailboxEntry> mailboxModel = new DefaultListModel<>();
    private final JList<MailboxEntry> mailboxList = new JList<>(mailboxModel);
    private final JLabel folderTitle = new JLabel("Inbox");
    private final JLabel folderSubtitle = new JLabel("Messages sent to your campus account");
    private final JLabel detailSubject = new JLabel("Select an email");
    private final JLabel detailMeta = new JLabel("Your selected email will appear here.");
    private final JTextArea detailBody = new JTextArea();
    private final JLabel listStatus = new JLabel(" ");
    private final JLabel detailStatus = new JLabel(" ");
    private final JButton composeButton = new JButton("Compose");
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton inboxButton = new JButton("Inbox");
    private final JButton sentButton = new JButton("Sent");
    private final JButton archivedButton = new JButton("Archived");
    private final JButton markReadButton = new JButton("Mark as read");
    private final JButton archiveButton = new JButton("Archive");
    private final JPanel detailActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final JPanel detailPanel = new JPanel(new BorderLayout(0, 12));

    private final Map<Long, String> userNames = new HashMap<>();
    private Folder folder = Folder.INBOX;
    private MailboxEntry selectedEntry;
    private boolean loading;

    public InternalEmailPanel(InternalEmailController controller, User currentUser,
                              ThemeConfig themeConfig, LongConsumer unreadCountListener) {
        if (controller == null || currentUser == null || themeConfig == null
                || unreadCountListener == null) {
            throw new IllegalArgumentException("Internal email panel dependencies are required.");
        }
        this.controller = controller;
        this.currentUser = currentUser;
        this.themeConfig = themeConfig;
        this.unreadCountListener = unreadCountListener;
        this.userNames.put(currentUser.getUserId(), currentUser.getFullName());
        setLayout(new BorderLayout());
        setOpaque(false);
        buildInterface();
        applyTheme();
        refreshDirectory();
        refreshMailbox();
        refreshUnreadCount();
    }

    private void buildInterface() {
        JPanel workspace = new JPanel(new BorderLayout(14, 0));
        workspace.setOpaque(false);
        workspace.add(buildMailboxPane(), BorderLayout.WEST);
        workspace.add(buildDetailPane(), BorderLayout.CENTER);
        add(workspace, BorderLayout.CENTER);
    }

    private JComponent buildMailboxPane() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setPreferredSize(new Dimension(320, 540));
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));
        panel.setBackground(UiTheme.surface(themeConfig));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        folderTitle.setFont(folderTitle.getFont().deriveFont(Font.BOLD, 20f));
        folderSubtitle.setFont(folderSubtitle.getFont().deriveFont(Font.PLAIN, 13f));
        heading.add(folderTitle);
        heading.add(Box.createVerticalStrut(4));
        heading.add(folderSubtitle);
        heading.add(Box.createVerticalStrut(14));

        JPanel actions = new JPanel(new GridLayout(1, 2, 7, 0));
        actions.setOpaque(false);
        styleButton(composeButton, true);
        styleButton(refreshButton, false);
        composeButton.addActionListener(event -> openComposeDialog());
        refreshButton.addActionListener(event -> refreshMailbox());
        actions.add(composeButton);
        actions.add(refreshButton);
        heading.add(actions);

        JPanel folders = new JPanel(new GridLayout(1, 3, 5, 0));
        folders.setOpaque(false);
        for (JButton button : List.of(inboxButton, sentButton, archivedButton)) {
            styleButton(button, false);
            folders.add(button);
        }
        inboxButton.addActionListener(event -> switchFolder(Folder.INBOX));
        sentButton.addActionListener(event -> switchFolder(Folder.SENT));
        archivedButton.addActionListener(event -> switchFolder(Folder.ARCHIVED));
        heading.add(Box.createVerticalStrut(10));
        heading.add(folders);

        mailboxList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        mailboxList.setFixedCellHeight(78);
        mailboxList.setCellRenderer(new MailboxRenderer());
        mailboxList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                MailboxEntry entry = mailboxList.getSelectedValue();
                if (entry != null) openEntry(entry);
            }
        });
        JScrollPane scroll = new JScrollPane(mailboxList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        listStatus.setFont(listStatus.getFont().deriveFont(Font.PLAIN, 12f));
        panel.add(heading, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(listStatus, BorderLayout.SOUTH);
        return panel;
    }

    private JComponent buildDetailPane() {
        detailPanel.setBorder(new EmptyBorder(20, 22, 18, 22));
        detailPanel.setBackground(UiTheme.surface(themeConfig));

        JPanel heading = new JPanel(new BorderLayout(8, 8));
        heading.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        detailSubject.setFont(detailSubject.getFont().deriveFont(Font.BOLD, 19f));
        detailMeta.setFont(detailMeta.getFont().deriveFont(Font.PLAIN, 13f));
        titles.add(detailSubject);
        titles.add(Box.createVerticalStrut(7));
        titles.add(detailMeta);
        heading.add(titles, BorderLayout.CENTER);

        detailActions.setOpaque(false);
        styleButton(markReadButton, false);
        styleButton(archiveButton, false);
        markReadButton.addActionListener(event -> markSelectedRead());
        archiveButton.addActionListener(event -> archiveSelected());
        detailActions.add(markReadButton);
        detailActions.add(archiveButton);
        heading.add(detailActions, BorderLayout.SOUTH);
        heading.setBorder(new EmptyBorder(0, 0, 14, 0));

        detailBody.setEditable(false);
        detailBody.setLineWrap(true);
        detailBody.setWrapStyleWord(true);
        detailBody.setFont(detailBody.getFont().deriveFont(14f));
        detailBody.setBorder(new EmptyBorder(16, 16, 16, 16));
        JScrollPane bodyScroll = new JScrollPane(detailBody);
        bodyScroll.setBorder(BorderFactory.createLineBorder(UiTheme.borderColor(themeConfig)));

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        detailStatus.setFont(detailStatus.getFont().deriveFont(Font.PLAIN, 12f));
        south.add(detailStatus, BorderLayout.CENTER);

        detailPanel.add(heading, BorderLayout.NORTH);
        detailPanel.add(bodyScroll, BorderLayout.CENTER);
        detailPanel.add(south, BorderLayout.SOUTH);
        return detailPanel;
    }

    private void switchFolder(Folder next) {
        if (folder == next) return;
        folder = next;
        selectedEntry = null;
        mailboxList.clearSelection();
        renderEmptyDetail();
        updateFolderHeading();
        refreshMailbox();
    }

    private void updateFolderHeading() {
        switch (folder) {
            case INBOX -> {
                folderTitle.setText("Inbox");
                folderSubtitle.setText("Messages sent to your campus account");
            }
            case SENT -> {
                folderTitle.setText("Sent");
                folderSubtitle.setText("Emails sent from your account");
            }
            case ARCHIVED -> {
                folderTitle.setText("Archived");
                folderSubtitle.setText("Messages you have archived");
            }
        }
        styleFolderButtons();
    }

    private void styleFolderButtons() {
        styleButton(inboxButton, folder == Folder.INBOX);
        styleButton(sentButton, folder == Folder.SENT);
        styleButton(archivedButton, folder == Folder.ARCHIVED);
    }

    private void refreshDirectory() {
        controller.getActiveUsers().whenComplete((users, error) -> {
            if (error == null && users != null) SwingUtilities.invokeLater(() -> {
                for (User user : users) userNames.put(user.getUserId(), user.getFullName());
                mailboxList.repaint();
                if (selectedEntry != null) openEntry(selectedEntry);
            });
        });
    }

    public void refreshMailbox() {
        if (loading) return;
        setLoading(true);
        listStatus.setText("Loading mailbox...");
        long selectedId = selectedEntry == null ? -1 : selectedEntry.getStableId();
        java.util.concurrent.CompletableFuture<?> request = switch (folder) {
            case SENT -> controller.getSent();
            case ARCHIVED -> controller.getArchived();
            case INBOX -> controller.getInbox(false);
        };
        request.thenAccept(result -> SwingUtilities.invokeLater(() -> {
            List<MailboxEntry> entries = new ArrayList<>();
            if (folder == Folder.SENT) {
                @SuppressWarnings("unchecked") List<InternalEmail> sent = (List<InternalEmail>) result;
                sent.forEach(email -> entries.add(MailboxEntry.sent(email)));
            } else {
                @SuppressWarnings("unchecked") List<EmailRecipient> received = (List<EmailRecipient>) result;
                received.forEach(item -> entries.add(MailboxEntry.received(item)));
            }
            replaceEntries(entries, selectedId);
            listStatus.setText(entries.isEmpty() ? emptyFolderMessage() : entries.size() + " email(s)");
            setLoading(false);
            refreshUnreadCount();
        })).exceptionally(error -> {
            SwingUtilities.invokeLater(() -> {
                listStatus.setText("Mailbox could not be loaded: " + safeMessage(error));
                setLoading(false);
            });
            return null;
        });
    }

    private void replaceEntries(List<MailboxEntry> entries, long selectedId) {
        mailboxModel.clear();
        int selectedIndex = -1;
        for (MailboxEntry entry : entries) {
            mailboxModel.addElement(entry);
            if (entry.getStableId() == selectedId) selectedIndex = mailboxModel.size() - 1;
        }
        if (selectedIndex >= 0) mailboxList.setSelectedIndex(selectedIndex);
        else if (!entries.isEmpty()) {
            selectedEntry = null;
            mailboxList.setSelectedIndex(0);
        }
        else if (entries.isEmpty()) {
            selectedEntry = null;
            renderEmptyDetail();
        }
    }

    private void openEntry(MailboxEntry entry) {
        selectedEntry = entry;
        InternalEmail email = entry.getEmail();
        detailSubject.setText(email.getSubject());
        String sender = userNames.getOrDefault(email.getSenderId(), "User #" + email.getSenderId());
        if (entry.isReceived()) {
            EmailRecipient recipient = entry.getRecipient();
            detailMeta.setText("From " + sender + "  •  Received " + formatDate(recipient.getReceivedAt())
                    + (recipient.isRead() ? "  •  Read" : "  •  Unread"));
            markReadButton.setVisible(!recipient.isRead());
            archiveButton.setVisible(!recipient.isArchived() && folder != Folder.ARCHIVED);
            if (!recipient.isRead()) {
                controller.markAsRead(recipient.getRecipientId()).whenComplete((updated, error) ->
                        SwingUtilities.invokeLater(() -> {
                            if (error == null && Boolean.TRUE.equals(updated)) {
                                detailMeta.setText("From " + sender + "  •  Received "
                                        + formatDate(recipient.getReceivedAt()) + "  •  Read");
                                refreshUnreadCount();
                                reloadCurrentFolderPreserving(entry.getStableId());
                            }
                        }));
            }
        } else {
            detailMeta.setText("Sent " + formatDate(email.getSentAt()) + "  •  Sent by you");
            markReadButton.setVisible(false);
            archiveButton.setVisible(false);
        }
        detailBody.setText(email.getBody());
        detailBody.setCaretPosition(0);
        detailStatus.setText("Email ID: " + email.getEmailId());
    }

    private void markSelectedRead() {
        if (selectedEntry == null || !selectedEntry.isReceived()) return;
        long stableId = selectedEntry.getStableId();
        long recipientId = selectedEntry.getRecipient().getRecipientId();
        controller.markAsRead(recipientId)
                .whenComplete((updated, error) -> SwingUtilities.invokeLater(() -> {
                    if (error != null) detailStatus.setText("Could not mark as read: " + safeMessage(error));
                    else {
                        detailStatus.setText(Boolean.TRUE.equals(updated) ? "Marked as read." : "Already read.");
                        reloadCurrentFolderPreserving(stableId);
                    }
                }));
    }

    private void archiveSelected() {
        if (selectedEntry == null || !selectedEntry.isReceived()) return;
        long id = selectedEntry.getStableId();
        controller.archive(selectedEntry.getRecipient().getRecipientId())
                .whenComplete((updated, error) -> SwingUtilities.invokeLater(() -> {
                    if (error != null) detailStatus.setText("Could not archive email: " + safeMessage(error));
                    else {
                        detailStatus.setText(Boolean.TRUE.equals(updated) ? "Email archived." : "Email was already archived.");
                        selectedEntry = null;
                        refreshMailbox();
                    }
                }));
    }

    private void reloadCurrentFolderPreserving(long id) {
        if (selectedEntry != null && selectedEntry.getStableId() == id) {
            refreshMailbox();
        }
    }

    private void refreshUnreadCount() {
        controller.countUnread().whenComplete((count, error) -> {
            if (error == null && count != null) SwingUtilities.invokeLater(() -> unreadCountListener.accept(count));
        });
    }

    private void openComposeDialog() {
        composeButton.setEnabled(false);
        listStatus.setText("Loading campus directory...");
        controller.getActiveUsers().whenComplete((users, error) -> SwingUtilities.invokeLater(() -> {
            composeButton.setEnabled(true);
            if (error != null) {
                listStatus.setText("Directory unavailable: " + safeMessage(error));
                return;
            }
            showComposeDialog(users);
            listStatus.setText(users.size() + " active recipient(s) available");
        }));
    }

    private void showComposeDialog(List<User> users) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Compose internal email",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setSize(720, 650);
        dialog.setMinimumSize(new Dimension(620, 560));
        dialog.setLocationRelativeTo(this);

        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBorder(new EmptyBorder(18, 18, 18, 18));
        content.setBackground(UiTheme.background(themeConfig));

        JLabel title = new JLabel("New campus email");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JLabel subtitle = new JLabel("Send a message to one or more active campus users.");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 13f));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(title);
        heading.add(Box.createVerticalStrut(5));
        heading.add(subtitle);
        content.add(heading, BorderLayout.NORTH);

        JList<User> recipientList = new JList<>(users.toArray(User[]::new));
        recipientList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        recipientList.setVisibleRowCount(6);
        recipientList.setCellRenderer(new UserRenderer());
        JScrollPane recipientScroll = new JScrollPane(recipientList);
        recipientScroll.setBorder(BorderFactory.createTitledBorder("Recipients (select multiple)"));

        JTextField subject = new JTextField();
        subject.setFont(subject.getFont().deriveFont(14f));
        subject.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Subject (maximum 200 characters)"),
                new EmptyBorder(5, 7, 5, 7)));
        JTextArea body = new JTextArea(9, 40);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setFont(body.getFont().deriveFont(14f));
        JScrollPane bodyScroll = new JScrollPane(body);
        bodyScroll.setBorder(BorderFactory.createTitledBorder("Message (maximum 20000 characters)"));

        JPanel fields = new JPanel(new BorderLayout(0, 10));
        fields.setOpaque(false);
        fields.add(recipientScroll, BorderLayout.NORTH);
        JPanel messageFields = new JPanel(new BorderLayout(0, 10));
        messageFields.setOpaque(false);
        messageFields.add(subject, BorderLayout.NORTH);
        messageFields.add(bodyScroll, BorderLayout.CENTER);
        fields.add(messageFields, BorderLayout.CENTER);
        content.add(fields, BorderLayout.CENTER);

        JLabel status = new JLabel(" ");
        JButton cancel = new JButton("Cancel");
        JButton send = new JButton("Send email");
        styleButton(send, true);
        styleButton(cancel, false);
        JPanel buttons = new JPanel(new BorderLayout(8, 0));
        buttons.setOpaque(false);
        buttons.add(status, BorderLayout.CENTER);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(cancel);
        right.add(send);
        buttons.add(right, BorderLayout.EAST);
        content.add(buttons, BorderLayout.SOUTH);

        cancel.addActionListener(event -> dialog.dispose());
        send.addActionListener(event -> {
            List<Long> ids = recipientList.getSelectedValuesList().stream().map(User::getUserId).toList();
            if (ids.isEmpty()) {
                status.setText("Select at least one recipient.");
                return;
            }
            if (subject.getText().isBlank() || body.getText().isBlank()) {
                status.setText("Subject and message are required.");
                return;
            }
            if (subject.getText().trim().length() > 200 || body.getText().trim().length() > 20_000) {
                status.setText("The subject or message exceeds its allowed length.");
                return;
            }
            send.setEnabled(false);
            cancel.setEnabled(false);
            status.setText("Sending securely...");
            controller.send(ids, subject.getText(), body.getText()).whenComplete((sent, error) ->
                    SwingUtilities.invokeLater(() -> {
                        if (error != null) {
                            send.setEnabled(true);
                            cancel.setEnabled(true);
                            status.setText("Send failed: " + safeMessage(error));
                        } else {
                            dialog.dispose();
                            folder = Folder.SENT;
                            updateFolderHeading();
                            refreshMailbox();
                            detailStatus.setText("Email sent successfully (ID " + sent.getEmailId() + ").");
                        }
                    }));
        });

        dialog.setContentPane(content);
        dialog.setVisible(true);
    }

    private void renderEmptyDetail() {
        detailSubject.setText("Select an email");
        detailMeta.setText("Your selected email will appear here.");
        detailBody.setText("");
        detailStatus.setText(" ");
        markReadButton.setVisible(false);
        archiveButton.setVisible(false);
    }

    private String emptyFolderMessage() {
        return switch (folder) {
            case INBOX -> "Your inbox is empty.";
            case SENT -> "You have not sent any emails yet.";
            case ARCHIVED -> "No archived emails.";
        };
    }

    private void setLoading(boolean value) {
        loading = value;
        refreshButton.setEnabled(!value);
        composeButton.setEnabled(!value);
        inboxButton.setEnabled(!value);
        sentButton.setEnabled(!value);
        archivedButton.setEnabled(!value);
    }

    public void applyTheme() {
        Color background = UiTheme.background(themeConfig);
        Color surface = UiTheme.surface(themeConfig);
        Color foreground = UiTheme.text(themeConfig);
        Color muted = UiTheme.muted(themeConfig);
        Color border = UiTheme.borderColor(themeConfig);
        setBackground(background);
        detailPanel.setBackground(surface);
        detailBody.setBackground(background);
        detailBody.setForeground(foreground);
        mailboxList.setBackground(surface);
        mailboxList.setForeground(foreground);
        mailboxList.setSelectionBackground(UiTheme.primary(themeConfig));
        mailboxList.setSelectionForeground(Color.WHITE);
        listStatus.setForeground(muted);
        detailStatus.setForeground(muted);
        detailMeta.setForeground(muted);
        folderSubtitle.setForeground(muted);
        detailBody.setCaretColor(foreground);
        styleFolderButtons();
        revalidate();
        repaint();
    }

    private void styleButton(JButton button, boolean primary) {
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.borderColor(themeConfig)),
                new EmptyBorder(9, 11, 9, 11)));
        button.setOpaque(true);
        button.setBackground(primary ? UiTheme.primary(themeConfig) : UiTheme.surface(themeConfig));
        button.setForeground(primary ? Color.WHITE : UiTheme.text(themeConfig));
    }

    private String senderName(long senderId) {
        return userNames.getOrDefault(senderId, "User #" + senderId);
    }

    private String formatDate(String value) {
        try {
            LocalDateTime date = LocalDateTime.parse(value);
            return date.format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));
        } catch (DateTimeParseException | NullPointerException ignored) {
            return value == null ? "Date unavailable" : value;
        }
    }

    private static String safeMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    private final class MailboxRenderer extends JPanel implements ListCellRenderer<MailboxEntry> {
        private final JLabel subject = new JLabel();
        private final JLabel sender = new JLabel();
        private final JLabel date = new JLabel();

        private MailboxRenderer() {
            setLayout(new BorderLayout(4, 5));
            setBorder(new EmptyBorder(10, 10, 10, 10));
            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            subject.setFont(subject.getFont().deriveFont(Font.BOLD, 13.5f));
            date.setFont(date.getFont().deriveFont(Font.PLAIN, 11f));
            top.add(subject, BorderLayout.CENTER);
            top.add(date, BorderLayout.EAST);
            sender.setFont(sender.getFont().deriveFont(Font.PLAIN, 12f));
            add(top, BorderLayout.NORTH);
            add(sender, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends MailboxEntry> list,
                                                      MailboxEntry entry, int index,
                                                      boolean selected, boolean focus) {
            InternalEmail email = entry.getEmail();
            subject.setText((entry.isReceived() && !entry.getRecipient().isRead() ? "●  " : "")
                    + email.getSubject());
            sender.setText(entry.isReceived() ? "From: " + senderName(email.getSenderId()) : "Sent by you");
            date.setText(formatDate(entry.isReceived() ? entry.getRecipient().getReceivedAt() : email.getSentAt()));
            Color bg = selected ? UiTheme.primary(themeConfig) : UiTheme.surface(themeConfig);
            setBackground(bg);
            subject.setForeground(selected ? Color.WHITE : UiTheme.text(themeConfig));
            sender.setForeground(selected ? Color.WHITE : UiTheme.muted(themeConfig));
            date.setForeground(selected ? Color.WHITE : UiTheme.muted(themeConfig));
            return this;
        }
    }

    private final class UserRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean selected, boolean focus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
            if (value instanceof User user) {
                label.setText(user.getFullName() + "  •  @" + user.getUsername()
                        + "  •  " + user.getRole().name().replace('_', ' '));
                label.setBorder(new EmptyBorder(7, 8, 7, 8));
            }
            return label;
        }
    }

    private static final class MailboxEntry {
        private final EmailRecipient recipient;
        private final InternalEmail sent;
        private MailboxEntry(EmailRecipient recipient, InternalEmail sent) {
            this.recipient = recipient;
            this.sent = sent;
        }
        static MailboxEntry received(EmailRecipient recipient) { return new MailboxEntry(recipient, null); }
        static MailboxEntry sent(InternalEmail email) { return new MailboxEntry(null, email); }
        boolean isReceived() { return recipient != null; }
        EmailRecipient getRecipient() { return recipient; }
        InternalEmail getEmail() { return isReceived() ? recipient.getEmail() : sent; }
        long getStableId() { return isReceived() ? recipient.getRecipientId() : sent.getEmailId(); }
    }
}
