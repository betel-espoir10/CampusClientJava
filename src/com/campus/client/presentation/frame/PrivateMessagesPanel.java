package com.campus.client.presentation.frame;

import com.campus.client.config.ThemeConfig;
import com.campus.client.controller.PrivateMessagingController;
import com.campus.client.model.PrivateConversationSummary;
import com.campus.client.model.PrivateMessage;
import com.campus.client.model.User;
import com.campus.client.presentation.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;

/** Two-pane private messaging workspace embedded in the authenticated dashboard. */

public class PrivateMessagesPanel extends JPanel {

    private final PrivateMessagingController controller;
    private final User currentUser;
    private final ThemeConfig themeConfig;

    private final DefaultListModel<PrivateConversationSummary> conversationModel = new DefaultListModel<>();
    private final JList<PrivateConversationSummary> conversationList = new JList<>(conversationModel);
    private final JPanel messageList = new JPanel();
    private final JScrollPane messageScroll = new JScrollPane(messageList);
    private final JLabel chatTitle = new JLabel("Select a conversation");
    private final JLabel chatSubtitle = new JLabel("Your private campus messages appear here.");
    private final JLabel listStatus = new JLabel(" ");
    private final JLabel chatStatus = new JLabel(" ");
    private final JTextArea composer = new JTextArea(3, 30);
    private final JButton sendButton = new JButton("Send message");
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton newMessageButton = new JButton("New message");
    private final JPanel chatHeader = new JPanel(new BorderLayout(8, 4));
    private final JPanel composerPanel = new JPanel(new BorderLayout(10, 8));
    private final JPanel chatBody = new JPanel(new BorderLayout(0, 12));

    private User selectedUser;
    private boolean loading;
    private boolean replacingConversations;
    private boolean polling;
    private final Timer pollTimer = new Timer(8000, event -> pollForUpdates());

    public PrivateMessagesPanel(PrivateMessagingController controller,
                                User currentUser, ThemeConfig themeConfig) {
        if (controller == null || currentUser == null || themeConfig == null) {
            throw new IllegalArgumentException("Messaging panel dependencies are required.");
        }
        this.controller = controller;
        this.currentUser = currentUser;
        this.themeConfig = themeConfig;
        setLayout(new BorderLayout());
        setOpaque(false);
        buildInterface();
        applyTheme();
        refreshData();
    }

    private void buildInterface() {
        JPanel workspace = new JPanel(new BorderLayout(14, 0));
        workspace.setOpaque(false);
        workspace.add(buildConversationPane(), BorderLayout.WEST);
        workspace.add(buildChatPane(), BorderLayout.CENTER);
        add(workspace, BorderLayout.CENTER);
    }

    private JComponent buildConversationPane() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setPreferredSize(new Dimension(300, 520));
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));
        panel.setBackground(UiTheme.surface(themeConfig));

        JPanel heading = new JPanel(new BorderLayout(0, 8));
        heading.setOpaque(false);
        JLabel title = new JLabel("Messages");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JLabel subtitle = new JLabel("Your recent conversations");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 13f));
        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.add(title);
        titleStack.add(Box.createVerticalStrut(4));
        titleStack.add(subtitle);
        heading.add(titleStack, BorderLayout.NORTH);

        JPanel actions = new JPanel(new GridLayout(1, 2, 7, 0));
        actions.setOpaque(false);
        styleButton(newMessageButton, true);
        styleButton(refreshButton, false);
        newMessageButton.addActionListener(event -> chooseRecipient());
        refreshButton.addActionListener(event -> refreshData());
        actions.add(newMessageButton);
        actions.add(refreshButton);
        heading.add(actions, BorderLayout.SOUTH);

        conversationList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        conversationList.setFixedCellHeight(76);
        conversationList.setCellRenderer(new ConversationRenderer());
        conversationList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !replacingConversations) {
                PrivateConversationSummary summary = conversationList.getSelectedValue();
                if (summary != null) openConversation(summary.getOtherUser());
            }
        });

        JScrollPane listScroll = new JScrollPane(conversationList);
        listScroll.setBorder(BorderFactory.createEmptyBorder());
        listScroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        listStatus.setFont(listStatus.getFont().deriveFont(Font.PLAIN, 12f));
        south.add(listStatus, BorderLayout.CENTER);

        panel.add(heading, BorderLayout.NORTH);
        panel.add(listScroll, BorderLayout.CENTER);
        panel.add(south, BorderLayout.SOUTH);
        return panel;
    }

    private JComponent buildChatPane() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBorder(new EmptyBorder(16, 18, 16, 18));
        panel.setBackground(UiTheme.surface(themeConfig));

        chatHeader.setOpaque(false);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        chatTitle.setFont(chatTitle.getFont().deriveFont(Font.BOLD, 17f));
        chatSubtitle.setFont(chatSubtitle.getFont().deriveFont(Font.PLAIN, 13f));
        heading.add(chatTitle);
        heading.add(Box.createVerticalStrut(4));
        heading.add(chatSubtitle);
        chatHeader.add(heading, BorderLayout.WEST);
        chatHeader.setBorder(new EmptyBorder(0, 0, 12, 0));

        messageList.setLayout(new BoxLayout(messageList, BoxLayout.Y_AXIS));
        messageList.setBorder(new EmptyBorder(12, 12, 12, 12));
        messageList.setBackground(UiTheme.background(themeConfig));
        messageScroll.setBorder(BorderFactory.createEmptyBorder());
        messageScroll.getVerticalScrollBar().setUnitIncrement(18);
        composer.setEnabled(false);
        sendButton.setEnabled(false);

        composer.setLineWrap(true);
        composer.setWrapStyleWord(true);
        composer.setFont(composer.getFont().deriveFont(14f));
        composer.setBorder(new EmptyBorder(10, 11, 10, 11));
        composer.setToolTipText("Write a private message (maximum 5000 characters)");
        composerPanel.setOpaque(false);
        JScrollPane editorScroll = new JScrollPane(composer);
        editorScroll.setBorder(BorderFactory.createLineBorder(UiTheme.borderColor(themeConfig)));
        styleButton(sendButton, true);
        sendButton.setPreferredSize(new Dimension(138, 42));
        sendButton.addActionListener(event -> sendCurrentMessage());
        composerPanel.add(editorScroll, BorderLayout.CENTER);
        composerPanel.add(sendButton, BorderLayout.EAST);

        JPanel south = new JPanel(new BorderLayout(0, 5));
        south.setOpaque(false);
        chatStatus.setFont(chatStatus.getFont().deriveFont(Font.PLAIN, 12f));
        south.add(chatStatus, BorderLayout.NORTH);
        south.add(composerPanel, BorderLayout.CENTER);

        panel.add(chatHeader, BorderLayout.NORTH);
        panel.add(messageScroll, BorderLayout.CENTER);
        panel.add(south, BorderLayout.SOUTH);
        chatBody.setOpaque(false);
        chatBody.add(panel, BorderLayout.CENTER);
        return chatBody;
    }

    public void refreshData() {
        if (loading) return;
        setLoading(true);
        listStatus.setText("Synchronizing conversations...");
        CompletableFuture<Void> acknowledge = controller.acknowledgePendingDelivery()
                .handle((messages, error) -> null);
        acknowledge.thenCompose(ignored -> controller.getRecentConversations())
                .thenAccept(summaries -> SwingUtilities.invokeLater(() -> {
                    replaceConversations(summaries);
                    listStatus.setText(summaries.isEmpty()
                            ? "No conversations yet. Start a new message."
                            : summaries.size() + " conversation(s)");
                    setLoading(false);
                })).exceptionally(error -> {
                    SwingUtilities.invokeLater(() -> {
                        listStatus.setText("Could not load conversations: " + safeMessage(error));
                        setLoading(false);
                    });
                    return null;
                });
    }

    private void replaceConversations(java.util.List<PrivateConversationSummary> summaries) {
        long selectedId = selectedUser == null ? -1 : selectedUser.getUserId();
        replacingConversations = true;
        conversationModel.clear();
        int selectedIndex = -1;
        for (PrivateConversationSummary summary : summaries) {
            conversationModel.addElement(summary);
            if (summary.getOtherUser().getUserId() == selectedId) {
                selectedIndex = conversationModel.size() - 1;
            }
        }
        if (selectedIndex >= 0) {
            conversationList.setSelectedIndex(selectedIndex);
        } else if (selectedUser != null) {
            conversationList.clearSelection();
        }
        replacingConversations = false;
    }


    private void pollForUpdates() {
        if (loading || polling || !isShowing()) return;
        polling = true;
        CompletableFuture<java.util.List<PrivateConversationSummary>> summaries =
                controller.getRecentConversations();
        CompletableFuture<java.util.List<PrivateMessage>> history = selectedUser == null
                ? CompletableFuture.completedFuture(java.util.List.of())
                : controller.getConversation(selectedUser.getUserId());
        summaries.thenCombine(history, (conversationSummaries, messages) -> {
            SwingUtilities.invokeLater(() -> {
                replaceConversations(conversationSummaries);
                if (selectedUser != null) {
                    renderMessages(messages);
                    markIncomingMessagesRead(messages, selectedUser.getUserId());
                }
                polling = false;
            });
            return null;
        }).exceptionally(error -> {
            SwingUtilities.invokeLater(() -> polling = false);
            return null;
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        pollTimer.start();
    }

    @Override
    public void removeNotify() {
        pollTimer.stop();
        super.removeNotify();
    }

    private void chooseRecipient() {
        setLoading(true);
        listStatus.setText("Loading campus users...");
        controller.getActiveUsers().whenComplete((users, error) ->
                SwingUtilities.invokeLater(() -> {
                    setLoading(false);
                    if (error != null) {
                        listStatus.setText("Could not load users: " + safeMessage(error));
                        return;
                    }
                    if (users.isEmpty()) {
                        listStatus.setText("No other active users are available.");
                        return;
                    }
                    JComboBox<User> recipients = new JComboBox<>(users.toArray(new User[0]));
                    recipients.setRenderer(new DefaultListCellRenderer() {
                        @Override public Component getListCellRendererComponent(JList<?> list,
                                                                                Object value, int index, boolean selected, boolean focus) {
                            super.getListCellRendererComponent(list, value, index, selected, focus);
                            if (value instanceof User user) {
                                setText(user.getFullName() + "  ·  " + user.getUsername());
                            }
                            return this;
                        }
                    });
                    int result = JOptionPane.showConfirmDialog(this, recipients,
                            "Start a private conversation", JOptionPane.OK_CANCEL_OPTION,
                            JOptionPane.PLAIN_MESSAGE);
                    if (result == JOptionPane.OK_OPTION && recipients.getSelectedItem() instanceof User user) {
                        openConversation(user);
                    }
                }));
    }

    private void openConversation(User user) {
        if (user == null) return;
        selectedUser = user;
        chatTitle.setText(user.getFullName());
        chatSubtitle.setText(user.getUsername() + "  ·  Private conversation");
        chatStatus.setText("Loading conversation...");
        composer.setEnabled(true);
        sendButton.setEnabled(true);
        controller.getConversation(user.getUserId()).whenComplete((messages, error) ->
                SwingUtilities.invokeLater(() -> {
                    if (selectedUser == null || selectedUser.getUserId() != user.getUserId()) return;
                    if (error != null) {
                        chatStatus.setText("Could not load messages: " + safeMessage(error));
                        return;
                    }
                    renderMessages(messages);
                    markIncomingMessagesRead(messages, user.getUserId());
                    chatStatus.setText(messages.isEmpty()
                            ? "This is the beginning of your conversation."
                            : messages.size() + " message(s) loaded");
                }));
    }

    private void markIncomingMessagesRead(java.util.List<PrivateMessage> messages, long otherUserId) {
        java.util.List<CompletableFuture<Boolean>> acknowledgements = new ArrayList<>();
        for (PrivateMessage message : messages) {
            if (message.getSenderId() == otherUserId
                    && message.getReceiverId() == currentUser.getUserId()
                    && !message.isRead()) {
                acknowledgements.add(controller.markAsRead(message.getMessageId())
                        .exceptionally(error -> false));
            }
        }
        if (!acknowledgements.isEmpty()) {
            CompletableFuture.allOf(acknowledgements.toArray(CompletableFuture<?>[]::new))
                    .thenRun(() -> SwingUtilities.invokeLater(this::refreshConversationsOnly));
        }
    }

    private void refreshConversationsOnly() {
        controller.getRecentConversations().whenComplete((summaries, error) ->
                SwingUtilities.invokeLater(() -> {
                    if (error == null) replaceConversations(summaries);
                }));
    }

    private void sendCurrentMessage() {
        if (selectedUser == null) {
            chatStatus.setText("Choose a conversation or start a new message first.");
            return;
        }
        String content = composer.getText();
        if (content == null || content.isBlank()) {
            chatStatus.setText("Write a message before sending.");
            return;
        }
        if (content.trim().length() > 5000) {
            chatStatus.setText("Messages cannot exceed 5000 characters.");
            return;
        }
        long receiverId = selectedUser.getUserId();
        setSending(true);
        chatStatus.setText("Sending securely...");
        controller.sendMessage(receiverId, content).whenComplete((message, error) ->
                SwingUtilities.invokeLater(() -> {
                    setSending(false);
                    if (error != null) {
                        chatStatus.setText("Message was not sent: " + safeMessage(error));
                        return;
                    }
                    composer.setText("");
                    chatStatus.setText("Message sent · " + formatDateTime(message.getSentAt()));
                    loadAfterSend(receiverId);
                }));
    }

    private void loadAfterSend(long receiverId) {
        controller.getConversation(receiverId).thenCombine(
                controller.getRecentConversations(), (messages, summaries) -> {
                    SwingUtilities.invokeLater(() -> {
                        if (selectedUser != null && selectedUser.getUserId() == receiverId) {
                            renderMessages(messages);
                            replaceConversations(summaries);
                        }
                    });
                    return null;
                }).exceptionally(error -> {
            SwingUtilities.invokeLater(() -> chatStatus.setText(
                    "Message sent, but the view could not refresh: " + safeMessage(error)));
            return null;
        });
    }

    private void renderMessages(java.util.List<PrivateMessage> messages) {
        messageList.removeAll();
        if (messages.isEmpty()) {
            JLabel empty = new JLabel("No messages yet. Say hello to start the conversation.");
            empty.setForeground(UiTheme.muted(themeConfig));
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            messageList.add(Box.createVerticalGlue());
            messageList.add(empty);
            messageList.add(Box.createVerticalGlue());
        } else {
            for (PrivateMessage message : messages) {
                boolean outgoing = message.getSenderId() == currentUser.getUserId();
                messageList.add(buildMessageBubble(message, outgoing));
                messageList.add(Box.createVerticalStrut(10));
            }
        }
        messageList.revalidate();
        messageList.repaint();
        SwingUtilities.invokeLater(() -> messageScroll.getVerticalScrollBar()
                .setValue(messageScroll.getVerticalScrollBar().getMaximum()));
    }

    private JComponent buildMessageBubble(PrivateMessage message, boolean outgoing) {
        JPanel line = new JPanel(new FlowLayout(outgoing ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        line.setOpaque(false);
        BubblePanel bubble = new BubblePanel(outgoing ? UiTheme.primary(themeConfig)
                : UiTheme.surface(themeConfig), UiTheme.borderColor(themeConfig));
        bubble.setLayout(new BorderLayout(0, 7));
        bubble.setBorder(new EmptyBorder(10, 13, 9, 13));
        bubble.setMaximumSize(new Dimension(520, Integer.MAX_VALUE));
        JTextArea text = new JTextArea(message.getContent());
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setEditable(false);
        text.setOpaque(false);
        text.setFocusable(false);
        text.setFont(text.getFont().deriveFont(14f));
        text.setForeground(outgoing ? Color.WHITE : UiTheme.text(themeConfig));
        text.setColumns(Math.min(48, Math.max(18, Math.min(message.getContent().length(), 48))));
        text.setRows(Math.max(1, (message.getContent().length() + 47) / 48));
        JLabel timestamp = new JLabel(formatDateTime(message.getSentAt())
                + (outgoing && message.isRead() ? "  ·  Read" : ""));
        timestamp.setFont(timestamp.getFont().deriveFont(Font.PLAIN, 11f));
        timestamp.setForeground(outgoing ? new Color(225, 235, 255) : UiTheme.muted(themeConfig));
        bubble.add(text, BorderLayout.CENTER);
        bubble.add(timestamp, BorderLayout.SOUTH);
        line.add(bubble);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        return line;
    }

    private void setLoading(boolean value) {
        loading = value;
        refreshButton.setEnabled(!value);
        newMessageButton.setEnabled(!value);
    }

    private void setSending(boolean value) {
        sendButton.setEnabled(!value);
        composer.setEnabled(!value);
    }

    private void styleButton(JButton button, boolean primary) {
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        button.setBorder(new EmptyBorder(10, 10, 10, 10));
        button.setOpaque(true);
        button.setBackground(primary ? UiTheme.primary(themeConfig) : UiTheme.surface(themeConfig));
        button.setForeground(primary ? Color.WHITE : UiTheme.text(themeConfig));
    }

    public void applyTheme() {
        Color background = UiTheme.background(themeConfig);
        Color surface = UiTheme.surface(themeConfig);
        Color text = UiTheme.text(themeConfig);
        Color muted = UiTheme.muted(themeConfig);
        Color border = UiTheme.borderColor(themeConfig);
        setBackground(background);
        for (Component component : new Component[]{conversationList, messageList}) {
            component.setBackground(component == messageList ? background : surface);
            component.setForeground(text);
        }
        conversationList.setSelectionBackground(UiTheme.primary(themeConfig));
        conversationList.setSelectionForeground(Color.WHITE);
        messageList.setBackground(background);
        composer.setBackground(surface);
        composer.setForeground(text);
        composer.setCaretColor(text);
        chatTitle.setForeground(text);
        chatSubtitle.setForeground(muted);
        listStatus.setForeground(muted);
        chatStatus.setForeground(muted);
        chatHeader.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, border));
        for (Component component : composerPanel.getComponents()) {
            if (component instanceof JScrollPane scroll) {
                scroll.setBorder(BorderFactory.createLineBorder(border));
            }
        }
        styleButton(newMessageButton, true);
        styleButton(sendButton, true);
        styleButton(refreshButton, false);
        conversationList.repaint();
        messageList.repaint();
    }

    private static String formatDateTime(String value) {
        if (value == null || value.isBlank()) return "";
        try {
            return OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("dd MMM, HH:mm"));
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDateTime.parse(value).format(DateTimeFormatter.ofPattern("dd MMM, HH:mm"));
            } catch (DateTimeParseException ignoredAgain) {
                return value;
            }
        }
    }

    private static String safeMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }

    private final class ConversationRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                                                                int index, boolean selected, boolean focus) {
            super.getListCellRendererComponent(list, value, index, selected, focus);
            if (value instanceof PrivateConversationSummary summary) {
                String preview = summary.getLastMessage().getContent().replaceAll("\\s+", " ");
                if (preview.length() > 38) preview = preview.substring(0, 35) + "...";
                String unread = summary.getUnreadCount() > 0 ? "  ·  " + summary.getUnreadCount() + " new" : "";
                setText("<html><div style='width:220px'><b>" + escape(summary.getOtherUser().getFullName())
                        + "</b><br><span style='font-size:10px'>" + escape(preview) + "</span><br>"
                        + "<span style='font-size:9px'>" + formatDateTime(summary.getLastActivityAt())
                        + escape(unread) + "</span></div></html>");
                setBorder(new EmptyBorder(10, 10, 10, 10));
                setBackground(selected ? UiTheme.primary(themeConfig) : UiTheme.surface(themeConfig));
                setForeground(selected ? Color.WHITE : UiTheme.text(themeConfig));
            }
            return this;
        }
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static final class BubblePanel extends JPanel {
        private final Color fill;
        private final Color outline;
        private BubblePanel(Color fill, Color outline) {
            this.fill = fill;
            this.outline = outline;
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g.setColor(outline);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
