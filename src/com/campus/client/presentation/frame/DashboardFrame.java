package com.campus.client.presentation.frame;


import com.campus.client.config.ThemeConfig;
import com.campus.client.controller.AuthController;
import com.campus.client.controller.PrivateMessagingController;
import com.campus.client.controller.GroupDiscussionController;
import com.campus.client.controller.InternalEmailController;
import com.campus.client.controller.UserController;
import com.campus.client.controller.AdminController;
import com.campus.client.model.enums.RoleName;
import com.campus.client.model.User;
import com.campus.client.presentation.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.function.BiConsumer;

// Presents the authenticated user's landing page and account summary.
public final class DashboardFrame extends JFrame {

    private final UserController userController;
    private final AdminController adminController;
    private final AuthController authController;
    private final PrivateMessagingController privateMessagingController;
    private final GroupDiscussionController groupDiscussionController;
    private final InternalEmailController internalEmailController;
    private final BiConsumer<Boolean, Throwable> onLogoutCompleted;
    private final Runnable onClose;
    private final ThemeConfig themeConfig;

    private User currentUser;

    private final JLabel welcomeLabel = new JLabel();
    private final JLabel subtitleLabel = new JLabel("Here is an overview of your campus account.");
    private final JLabel avatarLabel = new JLabel("U", SwingConstants.CENTER);
    private final JLabel fullNameValue = new JLabel();
    private final JLabel usernameValue = new JLabel();
    private final JLabel emailValue = new JLabel();
    private final JLabel roleValue = new JLabel();
    private final JLabel accountStatusValue = new JLabel();
    private final JLabel createdAtValue = new JLabel();
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel roleSummaryValue = new JLabel();
    private final JLabel memberSummaryValue = new JLabel();

    private final JButton logoutButton = new JButton("Sign out");
    private final JButton refreshButton = new JButton("Refresh profile");
    private final JButton themeButton = new JButton("Switch theme");

    private JPanel root;
    private JPanel heroCard;
    private JPanel profileCard;
    private JPanel sideCard;
    private JPanel topBar;
    private JPanel footer;
    private JPanel sidebar;
    private JPanel pageHost;
    private CardLayout pageLayout;
    private JButton overviewNavButton;
    private JButton profileNavButton;
    private JButton messagesNavButton;
    private JButton groupsNavButton;
    private JButton emailNavButton;
    private JButton adminNavButton;
    private ProfilePanel profilePanel;
    private AdminPanel adminPanel;
    private String activePage = "overview";
    private PrivateMessagesPanel privateMessagesPanel;
    private GroupDiscussionsPanel groupDiscussionsPanel;
    private InternalEmailPanel internalEmailPanel;

    public DashboardFrame(User user,
                          UserController userController,
                          AuthController authController,
                          PrivateMessagingController privateMessagingController,
                          GroupDiscussionController groupDiscussionController,
                          InternalEmailController internalEmailController,
                          AdminController adminController,
                          BiConsumer<Boolean, Throwable> onLogoutCompleted,
                          Runnable onClose,
                          ThemeConfig themeConfig) {
        super("CampusConnect | Dashboard");

        if (user == null || userController == null || authController == null
                || privateMessagingController == null || groupDiscussionController == null
                || internalEmailController == null || adminController == null
                || onLogoutCompleted == null || onClose == null || themeConfig == null) {
            throw new IllegalArgumentException("DashboardFrame dependencies are required.");
        }

        this.currentUser = user;
        this.userController = userController;
        this.authController = authController;
        this.privateMessagingController = privateMessagingController;
        this.groupDiscussionController = groupDiscussionController;
        this.internalEmailController = internalEmailController;
        this.adminController = adminController;
        this.onLogoutCompleted = onLogoutCompleted;
        this.onClose = onClose;
        this.themeConfig = themeConfig;

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                onClose.run();
            }
        });

        buildInterface();
        updateUser(user);
        setMinimumSize(new Dimension(980, 680));
        setSize(1180, 780);
        setLocationRelativeTo(null);
        applyTheme();
    }

    private void buildInterface() {
        root = new JPanel(new BorderLayout(0, 0));
        root.setBorder(new EmptyBorder(0, 0, 0, 0));

        sidebar = buildSidebar();
        JPanel mainArea = new JPanel(new BorderLayout(0, 18));
        mainArea.setBorder(new EmptyBorder(22, 26, 18, 26));
        mainArea.setOpaque(false);

        buildTopBar();
        buildFooter();
        mainArea.add(topBar, BorderLayout.NORTH);
        mainArea.add(buildPageHost(), BorderLayout.CENTER);
        mainArea.add(footer, BorderLayout.SOUTH);

        root.add(sidebar, BorderLayout.WEST);
        root.add(mainArea, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildSidebar() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(282, 700));
        panel.setBorder(new EmptyBorder(30, 18, 24, 18));
        panel.setBackground(Color.WHITE);

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        JLabel brandName = new JLabel("CAMPUSCONNECT");
        brandName.setForeground(new Color(18, 28, 45));
        brandName.setFont(brandName.getFont().deriveFont(Font.BOLD, 21f));
        JLabel brandCaption = new JLabel("CAMPUS PORTAL");
        brandCaption.setForeground(new Color(75, 87, 104));
        brandCaption.setFont(brandCaption.getFont().deriveFont(Font.BOLD, 12.5f));
        brand.add(brandName);
        brand.add(Box.createVerticalStrut(5));
        brand.add(brandCaption);

        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        JLabel section = new JLabel("WORKSPACE");
        section.setForeground(new Color(82, 94, 112));
        section.setFont(section.getFont().deriveFont(Font.BOLD, 13.5f));
        section.setBorder(new EmptyBorder(36, 10, 14, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);

        overviewNavButton = createNavButton("▦   Overview", "overview");
        profileNavButton = createNavButton("◉   My Profile", "profile");
        messagesNavButton = createNavButton("✉   Private messages", "messages");
        groupsNavButton = createNavButton("▣   Group discussions", "groups");
        emailNavButton = createNavButton("✉   Internal email", "email");
        navigation.add(section);
        navigation.add(overviewNavButton);
        navigation.add(Box.createVerticalStrut(7));
        navigation.add(profileNavButton);
        navigation.add(Box.createVerticalStrut(7));
        navigation.add(messagesNavButton);
        navigation.add(Box.createVerticalStrut(7));
        navigation.add(groupsNavButton);
        navigation.add(Box.createVerticalStrut(7));
        navigation.add(emailNavButton);
        navigation.add(Box.createVerticalStrut(7));
        if (currentUser.getRole() == RoleName.ADMINISTRATOR) {
            adminNavButton = createNavButton("⚙   Administration", "admin");
            navigation.add(adminNavButton);
            navigation.add(Box.createVerticalStrut(7));
        }

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        JLabel secure = new JLabel("●  Secure campus connection");
        secure.setForeground(new Color(28, 112, 78));
        secure.setFont(secure.getFont().deriveFont(Font.BOLD, 13f));
        JLabel version = new JLabel("CampusConnect  •  Desktop");
        version.setForeground(new Color(75, 87, 104));
        version.setFont(version.getFont().deriveFont(Font.PLAIN, 12.5f));
        bottom.add(new JSeparator());
        bottom.add(Box.createVerticalStrut(14));
        bottom.add(secure);
        bottom.add(Box.createVerticalStrut(8));
        bottom.add(version);

        panel.add(brand, BorderLayout.NORTH);
        panel.add(navigation, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JButton createNavButton(String text, String page) {
        JButton button = new JButton(text);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(14, 15, 14, 13));
        button.setFont(button.getFont().deriveFont(Font.BOLD, 15.5f));
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.addActionListener(event -> {
            showPage(page);
        });
        return button;
    }

    private JPanel buildPageHost() {
        pageLayout = new CardLayout();
        pageHost = new JPanel(pageLayout);
        pageHost.setOpaque(false);

        JPanel overview = new JPanel(new BorderLayout(0, 20));
        overview.setOpaque(false);
        overview.add(buildHeroCard(), BorderLayout.NORTH);
        JPanel summary = new JPanel(new GridBagLayout());
        summary.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.weightx = 0.67;
        gbc.insets = new Insets(0, 0, 0, 14);
        summary.add(buildProfileCard(), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.33;
        gbc.insets = new Insets(0, 0, 0, 0);
        summary.add(buildSideCard(), gbc);
        overview.add(summary, BorderLayout.CENTER);

        JPanel profilePage = new JPanel(new BorderLayout());
        profilePage.setOpaque(false);
        JLabel pageTitle = new JLabel("My profile");
        pageTitle.setFont(pageTitle.getFont().deriveFont(Font.BOLD, 25f));
        JLabel pageSubtitle = new JLabel("Review the account information stored by CampusServer.");
        pageSubtitle.setFont(pageSubtitle.getFont().deriveFont(Font.PLAIN, 12f));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(pageTitle);
        heading.add(Box.createVerticalStrut(6));
        heading.add(pageSubtitle);
        heading.add(Box.createVerticalStrut(20));
        profilePage.add(heading, BorderLayout.NORTH);
        profilePanel = new ProfilePanel(currentUser, userController, themeConfig, this::updateUser);
        profilePage.add(profilePanel, BorderLayout.CENTER);

        pageHost.add(overview, "overview");
        pageHost.add(profilePage, "profile");
        if (currentUser.getRole() == RoleName.ADMINISTRATOR) {
            adminPanel = new AdminPanel(adminController, themeConfig);
            pageHost.add(adminPanel, "admin");
        }

        privateMessagesPanel = new PrivateMessagesPanel(
                privateMessagingController, currentUser, themeConfig);
        pageHost.add(privateMessagesPanel, "messages");

        groupDiscussionsPanel = new GroupDiscussionsPanel(
                groupDiscussionController, currentUser, themeConfig);
        pageHost.add(groupDiscussionsPanel, "groups");

        internalEmailPanel = new InternalEmailPanel(internalEmailController, currentUser,
                themeConfig, count -> SwingUtilities.invokeLater(() -> {
            if (emailNavButton != null) {
                emailNavButton.setText(count > 0
                        ? "✉   Internal email (" + count + ")" : "✉   Internal email");
            }
        }));
        pageHost.add(internalEmailPanel, "email");

        showPage("overview");
        return pageHost;
    }

    private void showPage(String page) {
        activePage = page;
        pageLayout.show(pageHost, page);
        if ("groups".equals(page) && groupDiscussionsPanel != null) {
            groupDiscussionsPanel.refreshGroups();
        }
        if ("email".equals(page) && internalEmailPanel != null) {
            internalEmailPanel.refreshMailbox();
        }
        if ("admin".equals(page) && adminPanel != null) adminPanel.refreshUsers();
        updateNavigationStyles();
    }

    private void updateNavigationStyles() {
        if (overviewNavButton == null) return;
        styleNavButton(overviewNavButton, "overview".equals(activePage));
        styleNavButton(profileNavButton, "profile".equals(activePage));
        styleNavButton(messagesNavButton, "messages".equals(activePage));
        styleNavButton(groupsNavButton, "groups".equals(activePage));
        styleNavButton(emailNavButton, "email".equals(activePage));
        if (adminNavButton != null) styleNavButton(adminNavButton, "admin".equals(activePage));
    }

    private void styleNavButton(JButton button, boolean selected) {
        button.setOpaque(true);
        button.setBackground(selected ? new Color(225, 238, 255) : Color.WHITE);
        button.setForeground(new Color(20, 29, 43));
        button.setFont(button.getFont().deriveFont(Font.BOLD, 15.5f));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, selected ? new Color(35, 99, 210) : Color.WHITE),
                new EmptyBorder(14, 12, 14, 12)));
    }

    private void buildTopBar() {
        topBar = new JPanel(new BorderLayout(16, 10));
        topBar.setOpaque(false);

        JPanel brandBlock = new JPanel();
        brandBlock.setOpaque(false);
        brandBlock.setLayout(new BoxLayout(brandBlock, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel("CAMPUSCONNECT");
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 15f));
        JLabel brandCaption = new JLabel("CAMPUS COMMUNICATION PORTAL");
        brandCaption.setFont(brandCaption.getFont().deriveFont(Font.PLAIN, 11.5f));

        brandBlock.add(brand);
        brandBlock.add(Box.createVerticalStrut(3));
        brandBlock.add(brandCaption);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.setOpaque(false);

        styleActionButton(refreshButton, false);
        styleActionButton(themeButton, false);
        styleActionButton(logoutButton, true);

        refreshButton.addActionListener(event -> refreshProfile());
        themeButton.addActionListener(event -> {
            themeConfig.toggleTheme();
            applyTheme();
        });
        logoutButton.addActionListener(event -> logout());

        actions.add(refreshButton);
        actions.add(themeButton);
        actions.add(logoutButton);

        topBar.add(brandBlock, BorderLayout.WEST);
        topBar.add(actions, BorderLayout.EAST);
    }

    private JPanel buildHeroCard() {
        heroCard = new RoundedPanel(22);
        heroCard.setLayout(new BorderLayout(18, 12));
        heroCard.setBorder(new EmptyBorder(24, 26, 24, 26));

        JPanel textBlock = new JPanel();
        textBlock.setOpaque(false);
        textBlock.setLayout(new BoxLayout(textBlock, BoxLayout.Y_AXIS));

        JLabel eyebrow = new JLabel("YOUR CAMPUS SPACE");
        eyebrow.setFont(eyebrow.getFont().deriveFont(Font.BOLD, 11.5f));
        welcomeLabel.setFont(welcomeLabel.getFont().deriveFont(Font.BOLD, 31f));
        subtitleLabel.setFont(subtitleLabel.getFont().deriveFont(Font.PLAIN, 15f));

        textBlock.add(eyebrow);
        textBlock.add(Box.createVerticalStrut(8));
        textBlock.add(welcomeLabel);
        textBlock.add(Box.createVerticalStrut(6));
        textBlock.add(subtitleLabel);

        avatarLabel.setFont(avatarLabel.getFont().deriveFont(Font.BOLD, 26f));
        avatarLabel.setPreferredSize(new Dimension(68, 68));
        avatarLabel.setMinimumSize(new Dimension(68, 68));
        avatarLabel.setOpaque(true);

        JPanel avatarWrap = new JPanel(new GridBagLayout());
        avatarWrap.setOpaque(false);
        avatarWrap.add(avatarLabel);

        heroCard.add(textBlock, BorderLayout.CENTER);
        heroCard.add(avatarWrap, BorderLayout.EAST);
        return heroCard;
    }

    private JPanel buildProfileCard() {
        profileCard = createCardPanel();
        profileCard.setLayout(new BorderLayout(0, 18));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel title = new JLabel("Account information");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 21f));
        JLabel description = new JLabel("Your personal details registered with CampusServer.");
        description.setFont(description.getFont().deriveFont(Font.PLAIN, 13.5f));

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.add(title);
        titleStack.add(Box.createVerticalStrut(5));
        titleStack.add(description);
        heading.add(titleStack, BorderLayout.WEST);

        JPanel details = new JPanel(new GridBagLayout());
        details.setOpaque(false);
        addDetailRow(details, 0, "FULL NAME", fullNameValue);
        addDetailRow(details, 1, "USERNAME", usernameValue);
        addDetailRow(details, 2, "EMAIL ADDRESS", emailValue);
        addDetailRow(details, 3, "ACCOUNT ROLE", roleValue);
        addDetailRow(details, 4, "ACCOUNT STATUS", accountStatusValue);
        addDetailRow(details, 5, "MEMBER SINCE", createdAtValue);

        profileCard.add(heading, BorderLayout.NORTH);
        profileCard.add(details, BorderLayout.CENTER);
        return profileCard;
    }

    private JPanel buildSideCard() {
        sideCard = createCardPanel();
        sideCard.setLayout(new BoxLayout(sideCard, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Account summary");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JLabel roleCaption = new JLabel("YOUR ROLE");
        roleCaption.setFont(roleCaption.getFont().deriveFont(Font.BOLD, 11.5f));
        JLabel memberCaption = new JLabel("MEMBERSHIP");
        memberCaption.setFont(memberCaption.getFont().deriveFont(Font.BOLD, 11.5f));

        roleSummaryValue.setFont(roleSummaryValue.getFont().deriveFont(Font.BOLD, 19f));
        memberSummaryValue.setFont(memberSummaryValue.getFont().deriveFont(Font.BOLD, 15f));

        JLabel secureTitle = new JLabel("Secure connection");
        secureTitle.setFont(secureTitle.getFont().deriveFont(Font.BOLD, 13f));
        JLabel secureDescription = new JLabel(
                "<html>Your account information is exchanged with CampusServer " +
                        "through the configured secure connection.</html>");
        secureDescription.setFont(secureDescription.getFont().deriveFont(Font.PLAIN, 13.5f));

        sideCard.add(title);
        sideCard.add(Box.createVerticalStrut(22));
        sideCard.add(roleCaption);
        sideCard.add(Box.createVerticalStrut(5));
        sideCard.add(roleSummaryValue);
        sideCard.add(Box.createVerticalStrut(18));
        sideCard.add(new JSeparator());
        sideCard.add(Box.createVerticalStrut(18));
        sideCard.add(memberCaption);
        sideCard.add(Box.createVerticalStrut(5));
        sideCard.add(memberSummaryValue);
        sideCard.add(Box.createVerticalStrut(22));
        sideCard.add(new JSeparator());
        sideCard.add(Box.createVerticalStrut(18));
        sideCard.add(secureTitle);
        sideCard.add(Box.createVerticalStrut(7));
        sideCard.add(secureDescription);
        return sideCard;
    }

    private void buildFooter() {
        footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 12.5f));
        footer.add(statusLabel, BorderLayout.WEST);
        JLabel footerNote = new JLabel("CampusConnect  •  Powered by CampusServer");
        footerNote.setFont(footerNote.getFont().deriveFont(Font.PLAIN, 11.5f));
        footer.add(footerNote, BorderLayout.EAST);
    }

    private JPanel createCardPanel() {
        JPanel panel = new RoundedPanel(18);
        panel.setBorder(new EmptyBorder(22, 22, 22, 22));
        return panel;
    }

    private void addDetailRow(JPanel panel, int row, String caption, JLabel value) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.NORTHWEST;
        labelConstraints.insets = new Insets(13, 0, 13, 22);
        labelConstraints.weightx = 0;
        JLabel label = new JLabel(caption);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 11.5f));
        panel.add(label, labelConstraints);

        GridBagConstraints valueConstraints = new GridBagConstraints();
        valueConstraints.gridx = 1;
        valueConstraints.gridy = row;
        valueConstraints.anchor = GridBagConstraints.WEST;
        valueConstraints.fill = GridBagConstraints.HORIZONTAL;
        valueConstraints.insets = new Insets(13, 0, 13, 0);
        valueConstraints.weightx = 1;
        value.setFont(value.getFont().deriveFont(Font.PLAIN, 15f));
        panel.add(value, valueConstraints);
    }

    private void styleActionButton(JButton button, boolean primary) {
        button.setFocusPainted(false);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 12.5f));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 218, 230)),
                new EmptyBorder(9, 13, 9, 13)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
        if (primary) {
            button.setBackground(new Color(37, 99, 235));
            button.setForeground(Color.WHITE);
        }
    }

    public void updateUser(User user) {
        if (user == null) return;
        currentUser = user;
        if (profilePanel != null) profilePanel.updateUser(user);
        String fullName = safe(user.getFullName(), "Campus user");
        String role = formatRole(user.getRole().name());

        welcomeLabel.setText("Welcome, " + fullName);
        fullNameValue.setText(fullName);
        usernameValue.setText(safe(user.getUsername(), "Not available"));
        emailValue.setText(safe(user.getEmail(), "Not available"));
        roleValue.setText(role);
        roleSummaryValue.setText(role);
        accountStatusValue.setText(user.isActive() ? "Active" : "Inactive");
        createdAtValue.setText(formatDate(user.getCreatedAt()));
        memberSummaryValue.setText(formatDateShort(user.getCreatedAt()));
        avatarLabel.setText(initials(fullName));
        applyTheme();
    }

    private void refreshProfile() {
        setStatus("Refreshing your account information...");
        refreshButton.setEnabled(false);

        userController.getProfile().whenComplete((user, error) ->
                SwingUtilities.invokeLater(() -> {
                    refreshButton.setEnabled(true);
                    if (error != null) {
                        setStatus("Profile refresh failed: " + safeMessage(error));
                    } else {
                        updateUser(user);
                        setStatus("Your account information is up to date.");
                    }
                }));
    }

    private void logout() {
        setBusy(true);
        setStatus("Signing out securely...");
        authController.logout().whenComplete((loggedOut, error) ->
                SwingUtilities.invokeLater(() ->
                        onLogoutCompleted.accept(Boolean.TRUE.equals(loggedOut), error)));
    }

    public void setBusy(boolean busy) {
        logoutButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        themeButton.setEnabled(!busy);
    }

    public void showStatus(String message) {
        setStatus(message);
    }

    private void setStatus(String message) {
        statusLabel.setText(message == null || message.isBlank() ? " " : message);
    }

    private void applyTheme() {
        UiTheme.applyLookAndFeelDefaults(themeConfig);
        SwingUtilities.updateComponentTreeUI(this);
        Color background = UiTheme.background(themeConfig);
        Color surface = UiTheme.surface(themeConfig);
        Color foreground = UiTheme.text(themeConfig);
        Color muted = UiTheme.muted(themeConfig);
        Color border = UiTheme.borderColor(themeConfig);
        Color accent = UiTheme.primary(themeConfig);
        styleTree(getContentPane(), background, surface, foreground, muted, border, accent);
        if (sidebar != null) {
            sidebar.setBackground(Color.WHITE);
            styleSidebarTree(sidebar);
            updateNavigationStyles();
        }
        if (privateMessagesPanel != null) privateMessagesPanel.applyTheme();
        if (groupDiscussionsPanel != null) groupDiscussionsPanel.refreshTheme();
        if (internalEmailPanel != null) internalEmailPanel.applyTheme();
        if (profilePanel != null) profilePanel.applyTheme();
        if (adminPanel != null) adminPanel.applyTheme();
        applyReadableTypography(pageHost);
        repaint();
    }

    /** Enforces a readable minimum typography size consistently across every content panel. */
    private void applyReadableTypography(Component component) {
        if (component == null) return;
        Font font = component.getFont();
        if (font != null && font.getSize2D() < 13.0f) {
            component.setFont(font.deriveFont(13.0f));
        }
        if (component instanceof JTable table) {
            table.setFont(table.getFont().deriveFont(13.0f));
            table.setRowHeight(Math.max(table.getRowHeight(), 32));
            if (table.getTableHeader() != null) {
                table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 13.0f));
            }
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) applyReadableTypography(child);
        }
    }

    private void styleSidebarTree(Component component) {
        if (component instanceof JLabel label) {
            label.setFont(label.getFont().deriveFont(label.getFont().isBold() ? Font.BOLD : Font.PLAIN,
                    Math.max(label.getFont().getSize2D(), 13f)));
            String text = label.getText();
            if (text != null && text.contains("CAMPUSCONNECT")) {
                label.setForeground(new Color(18, 28, 45));
            } else if (text != null && text.contains("Secure campus")) {
                label.setForeground(new Color(28, 112, 78));
            } else {
                label.setForeground(new Color(55, 66, 82));
            }
        } else if (component instanceof JSeparator separator) {
            separator.setForeground(new Color(210, 218, 229));
            separator.setBackground(new Color(210, 218, 229));
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                styleSidebarTree(child);
            }
        }
    }

    private void styleTree(Component component, Color background, Color surface,
                           Color foreground, Color muted, Color border, Color accent) {
        if (component instanceof RoundedPanel panel) {
            panel.setFill(surface);
            panel.setOutline(border);
        } else if (component instanceof JPanel panel) {
            if (panel == root) panel.setBackground(background);
            else if (panel.isOpaque()) panel.setBackground(surface);
        }

        if (component instanceof JLabel label) {
            label.setForeground(foreground);
            if (label == subtitleLabel || label == statusLabel) label.setForeground(muted);
            if (label == avatarLabel) {
                label.setBackground(accent);
                label.setForeground(Color.WHITE);
            }
            if (label == welcomeLabel) label.setForeground(foreground);
        } else if (component instanceof JButton button) {
            if (button == logoutButton) {
                button.setBackground(accent);
                button.setForeground(Color.WHITE);
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(accent),
                        new EmptyBorder(9, 13, 9, 13)));
            } else {
                button.setBackground(surface);
                button.setForeground(foreground);
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(border),
                        new EmptyBorder(9, 13, 9, 13)));
            }
        } else if (component instanceof JSeparator separator) {
            separator.setForeground(border);
            separator.setBackground(border);
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                styleTree(child, background, surface, foreground, muted, border, accent);
            }
        }
    }

    private static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String initials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isBlank()) return "U";
        if (parts.length == 1) return parts[0].substring(0, 1).toUpperCase();
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                .toUpperCase();
    }

    private static String formatRole(String role) {
        if (role == null || role.isBlank()) return "User";
        String[] words = role.toLowerCase().split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                if (result.length() > 0) result.append(' ');
                result.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1));
            }
        }
        return result.toString();
    }

    private static String formatDate(String value) {
        if (value == null || value.isBlank()) return "Not available";
        try {
            return OffsetDateTime.parse(value).format(
                    DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDateTime.parse(value).format(
                        DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));
            } catch (DateTimeParseException ignoredAgain) {
                return value;
            }
        }
    }

    private static String formatDateShort(String value) {
        if (value == null || value.isBlank()) return "Not available";
        try {
            return OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("MMM yyyy"));
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDateTime.parse(value).format(DateTimeFormatter.ofPattern("MMM yyyy"));
            } catch (DateTimeParseException ignoredAgain) {
                return value;
            }
        }
    }

    private static String safeMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage() == null
                ? current.getClass().getSimpleName() : current.getMessage();
    }

    // A lightweight rounded panel keeps the interface dependency-free.
    private static final class RoundedPanel extends JPanel {
        private final int radius;
        private Color fill = Color.WHITE;
        private Color outline = new Color(226, 232, 240);

        private RoundedPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        private void setFill(Color fill) { this.fill = fill; }
        private void setOutline(Color outline) { this.outline = outline; }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1,
                    radius, radius);
            g2.setColor(outline);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1,
                    radius, radius);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }
}
