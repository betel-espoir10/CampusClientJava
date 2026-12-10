package com.campus.client.presentation.frame;

import com.campus.client.config.ThemeConfig;
import com.campus.client.controller.AuthController;
import com.campus.client.model.User;
import com.campus.client.presentation.UiTheme;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Arrays;
import java.util.function.Consumer;

// Provides the sign-in screen and forwards authentication requests to the controller.
public final class LoginFrame extends JFrame {

    private static final Color BRAND_BLUE = new Color(37, 99, 235);
    private static final Color BRAND_NAVY = new Color(15, 35, 75);

    private final AuthController authController;
    private final Consumer<User> onLoginSucceeded;
    private final Runnable onRegisterRequested;
    private final Runnable onClose;
    private final ThemeConfig themeConfig;

    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton loginButton = new JButton("Sign in");
    private final JButton registerButton = new JButton("Create a student account");
    private final JButton themeButton = new JButton("Dark mode");
    private final JToggleButton showPasswordButton = new JToggleButton("Show");
    private final JLabel connectionLabel = new JLabel("Connecting securely to CampusServer...");
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel formTitle = new JLabel("Welcome back");
    private final JLabel formSubtitle = new JLabel("Sign in to continue to your campus workspace.");
    private final JLabel brandLabel = new JLabel("CAMPUSCONNECT");
    private final JPanel root = new JPanel(new BorderLayout());
    private final JPanel formArea = new JPanel(new GridBagLayout());
    private final JPanel formCard = new JPanel();
    private final HeroPanel heroPanel = new HeroPanel();
    private boolean connected;
    private boolean busy;

    public LoginFrame(AuthController authController,
                      Consumer<User> onLoginSucceeded,
                      Runnable onRegisterRequested,
                      Runnable onClose,
                      ThemeConfig themeConfig) {
        super("CampusConnect | Sign in");

        if (authController == null || onLoginSucceeded == null
                || onRegisterRequested == null || onClose == null
                || themeConfig == null) {
            throw new IllegalArgumentException("LoginFrame dependencies are required.");
        }

        this.authController = authController;
        this.onLoginSucceeded = onLoginSucceeded;
        this.onRegisterRequested = onRegisterRequested;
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
        setMinimumSize(new Dimension(860, 610));
        setSize(1080, 720);
        setLocationRelativeTo(null);
        applyTheme();
    }

    private void buildInterface() {
        root.add(heroPanel, BorderLayout.WEST);
        root.add(buildFormArea(), BorderLayout.CENTER);
        setContentPane(root);

        loginButton.addActionListener(event -> submitLogin());
        registerButton.addActionListener(event -> onRegisterRequested.run());
        themeButton.addActionListener(event -> {
            if (themeConfig.canSwitchTheme()) {
                themeConfig.toggleTheme();
                applyTheme();
            }
        });
        showPasswordButton.addActionListener(event -> {
            boolean visible = showPasswordButton.isSelected();
            passwordField.setEchoChar(visible ? (char) 0 : '\u2022');
            showPasswordButton.setText(visible ? "Hide" : "Show");
            passwordField.requestFocusInWindow();
        });

        usernameField.addActionListener(event -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(event -> submitLogin());
        // Pressing Enter in the password field submits through its action listener.
        // The root pane default button also supports Enter from other form components.
        getRootPane().setDefaultButton(loginButton);
    }

    private JPanel buildFormArea() {
        formArea.setBorder(new EmptyBorder(24, 34, 24, 34));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topBar.setOpaque(false);
        themeButton.setFocusPainted(false);
        themeButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        topBar.add(themeButton);

        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBorder(new EmptyBorder(28, 34, 28, 34));
        formCard.setPreferredSize(new Dimension(440, 500));
        formCard.setMaximumSize(new Dimension(440, 540));

        brandLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        formTitle.setFont(new Font("SansSerif", Font.BOLD, 34));
        formSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));

        addLeftAligned(formCard, brandLabel);
        formCard.add(Box.createVerticalStrut(22));
        addLeftAligned(formCard, formTitle);
        formCard.add(Box.createVerticalStrut(8));
        addLeftAligned(formCard, formSubtitle);
        formCard.add(Box.createVerticalStrut(32));

        addField("USERNAME", usernameField);
        formCard.add(Box.createVerticalStrut(20));
        addPasswordField();
        formCard.add(Box.createVerticalStrut(26));

        loginButton.setFont(new Font("SansSerif", Font.BOLD, 15));
        loginButton.setPreferredSize(new Dimension(360, 48));
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        loginButton.setFocusPainted(false);
        loginButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        formCard.add(loginButton);
        formCard.add(Box.createVerticalStrut(13));

        registerButton.setFont(new Font("SansSerif", Font.BOLD, 13));
        registerButton.setPreferredSize(new Dimension(360, 44));
        registerButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        registerButton.setFocusPainted(false);
        registerButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        registerButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        formCard.add(registerButton);
        formCard.add(Box.createVerticalStrut(20));

        connectionLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        connectionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formCard.add(connectionLabel);
        formCard.add(Box.createVerticalStrut(7));
        formCard.add(statusLabel);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1;
        constraints.weighty = 0;
        constraints.anchor = GridBagConstraints.NORTHEAST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        formArea.add(topBar, constraints);

        constraints.gridy = 1;
        constraints.weighty = 1;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.fill = GridBagConstraints.NONE;
        formArea.add(formCard, constraints);
        return formArea;
    }

    private void addField(String labelText, JTextField field) {
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("SansSerif", Font.BOLD, 11));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setFont(new Font("SansSerif", Font.PLAIN, 14));
        field.setPreferredSize(new Dimension(360, 46));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        field.setBorder(new RoundedFieldBorder());
        field.setMargin(new Insets(0, 13, 0, 13));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        formCard.add(label);
        formCard.add(Box.createVerticalStrut(9));
        formCard.add(field);
    }

    private void addPasswordField() {
        JLabel label = new JLabel("PASSWORD");
        label.setFont(new Font("SansSerif", Font.BOLD, 11));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel passwordRow = new JPanel(new BorderLayout(8, 0));
        passwordRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        passwordRow.setPreferredSize(new Dimension(360, 46));
        passwordRow.setBorder(new RoundedFieldBorder());

        passwordField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        passwordField.setBorder(new EmptyBorder(0, 13, 0, 4));
        passwordField.setEchoChar('\u2022');
        showPasswordButton.setFont(new Font("SansSerif", Font.BOLD, 11));
        showPasswordButton.setBorder(new EmptyBorder(0, 8, 0, 12));
        showPasswordButton.setFocusPainted(false);
        showPasswordButton.setContentAreaFilled(false);
        showPasswordButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        passwordRow.add(passwordField, BorderLayout.CENTER);
        passwordRow.add(showPasswordButton, BorderLayout.EAST);

        formCard.add(label);
        formCard.add(Box.createVerticalStrut(9));
        formCard.add(passwordRow);
    }

    private void addLeftAligned(JPanel parent, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(component);
    }

    private void submitLogin() {
        if (busy) return;
        if (!connected) {
            setStatus("A secure connection to CampusServer is required.", true);
            return;
        }

        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();
        if (username.isEmpty() || password.length == 0) {
            Arrays.fill(password, '\0');
            setStatus("Enter your username and password to continue.", true);
            if (username.isEmpty()) usernameField.requestFocusInWindow();
            else passwordField.requestFocusInWindow();
            return;
        }

        setBusy(true);
        setStatus("Signing in securely...", false);
        authController.login(username, password).whenComplete((user, error) ->
                SwingUtilities.invokeLater(() -> {
                    Arrays.fill(password, '\0');
                    passwordField.setText("");
                    setBusy(false);
                    if (error != null) {
                        setStatus("Sign-in failed: " + safeMessage(error), true);
                        passwordField.requestFocusInWindow();
                    } else {
                        onLoginSucceeded.accept(user);
                    }
                }));
    }

    public void setConnectionState(boolean connected, String message) {
        this.connected = connected;
        loginButton.setEnabled(connected && !busy);
        registerButton.setEnabled(connected && !busy);
        connectionLabel.setText(connected
                ? "●  Secure connection established"
                : "○  Secure connection unavailable");
        setStatus(message == null || message.isBlank()
                ? (connected ? "Ready to sign in." : "Waiting for CampusServer...")
                : message, !connected);
        applyButtonStyles();
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        loginButton.setEnabled(!busy && connected);
        registerButton.setEnabled(!busy && connected);
        usernameField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        showPasswordButton.setEnabled(!busy);
        themeButton.setEnabled(!busy && themeConfig.canSwitchTheme());
    }

    private void setStatus(String message, boolean warning) {
        statusLabel.setText("<html><div style='width:340px'>"
                + escapeHtml(message) + "</div></html>");
        statusLabel.setForeground(warning
                ? new Color(190, 65, 65)
                : (UiTheme.isDark(themeConfig) ? new Color(134, 239, 172)
                : new Color(22, 120, 75)));
    }

    private void applyTheme() {
        boolean dark = UiTheme.isDark(themeConfig);
        Color background = UiTheme.background(themeConfig);
        Color surface = UiTheme.surface(themeConfig);
        Color foreground = UiTheme.text(themeConfig);
        Color muted = UiTheme.muted(themeConfig);
        Color border = UiTheme.borderColor(themeConfig);

        root.setBackground(background);
        formArea.setBackground(background);
        formCard.setBackground(surface);
        formCard.setOpaque(true);
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                new EmptyBorder(28, 34, 28, 34)));

        brandLabel.setForeground(UiTheme.primary(themeConfig));
        formTitle.setForeground(foreground);
        formSubtitle.setForeground(muted);
        connectionLabel.setForeground(connected
                ? (dark ? new Color(134, 239, 172) : new Color(22, 120, 75))
                : muted);
        usernameField.setBackground(dark ? new Color(24, 34, 52) : Color.WHITE);
        usernameField.setForeground(foreground);
        usernameField.setCaretColor(foreground);
        passwordField.setBackground(dark ? new Color(24, 34, 52) : Color.WHITE);
        passwordField.setForeground(foreground);
        passwordField.setCaretColor(foreground);
        showPasswordButton.setForeground(UiTheme.primary(themeConfig));
        themeButton.setText(dark ? "Light mode" : "Dark mode");
        themeButton.setForeground(foreground);
        themeButton.setBackground(surface);
        themeButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                new EmptyBorder(8, 14, 8, 14)));
        heroPanel.repaint();
        applyButtonStyles();
        repaint();
    }

    private void applyButtonStyles() {
        boolean dark = UiTheme.isDark(themeConfig);
        loginButton.setBackground(UiTheme.primary(themeConfig));
        loginButton.setForeground(Color.WHITE);
        loginButton.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        loginButton.setOpaque(true);

        registerButton.setBackground(dark ? new Color(42, 55, 76) : new Color(239, 244, 252));
        registerButton.setForeground(UiTheme.primary(themeConfig));
        registerButton.setBorder(BorderFactory.createLineBorder(UiTheme.borderColor(themeConfig)));
        registerButton.setOpaque(true);
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String safeMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage() == null
                ? current.getClass().getSimpleName() : current.getMessage();
    }

    // Draws a branded gradient panel without requiring external image assets.
    private final class HeroPanel extends JPanel {
        private HeroPanel() {
            setPreferredSize(new Dimension(390, 700));
            setMinimumSize(new Dimension(300, 0));
            setLayout(new GridBagLayout());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                boolean dark = UiTheme.isDark(themeConfig);
                Color start = dark ? new Color(11, 24, 48) : BRAND_NAVY;
                Color end = dark ? new Color(23, 61, 112) : new Color(37, 99, 235);
                g2.setPaint(new GradientPaint(0, 0, start,
                        getWidth(), getHeight(), end));
                g2.fillRect(0, 0, getWidth(), getHeight());

                g2.setColor(new Color(255, 255, 255, 22));
                g2.fillOval(getWidth() - 155, -95, 280, 280);
                g2.fillOval(-115, getHeight() - 205, 300, 300);

                int left = 42;
                g2.setColor(new Color(255, 255, 255, 235));
                g2.setFont(new Font("SansSerif", Font.BOLD, 14));
                g2.drawString("CAMPUSCONNECT", left, 58);
                g2.setColor(new Color(255, 255, 255, 170));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g2.drawString("CAMPUS COMMUNICATION PLATFORM", left, 80);

                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 34));
                drawWrapped(g2, "Your campus.\nOne connected community.",
                        left, Math.max(205, getHeight() / 2 - 55), 290, 43);

                g2.setColor(new Color(255, 255, 255, 205));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
                drawWrapped(g2,
                        "Communicate, collaborate and stay informed through your university's secure network.",
                        left, Math.max(330, getHeight() / 2 + 65), 285, 25);

                g2.setColor(new Color(255, 255, 255, 195));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
                g2.drawString("SECURE  •  PRIVATE  •  CONNECTED", left, getHeight() - 42);
            } finally {
                g2.dispose();
            }
        }

        private void drawWrapped(Graphics2D g2, String text,
                                 int x, int y, int maxWidth, int lineHeight) {
            for (String paragraph : text.split("\\n")) {
                StringBuilder line = new StringBuilder();
                for (String word : paragraph.split(" ")) {
                    String candidate = line.length() == 0
                            ? word : line + " " + word;
                    if (g2.getFontMetrics().stringWidth(candidate) > maxWidth
                            && line.length() > 0) {
                        g2.drawString(line.toString(), x, y);
                        y += lineHeight;
                        line = new StringBuilder(word);
                    } else {
                        line = new StringBuilder(candidate);
                    }
                }
                if (line.length() > 0) {
                    g2.drawString(line.toString(), x, y);
                    y += lineHeight;
                }
            }
        }
    }

    // Gives text inputs a consistent rounded outline across supported Swing look and feels.
    private static final class RoundedFieldBorder extends AbstractBorder {
        @Override
        public void paintBorder(Component component, Graphics graphics,
                                int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                Color line = component.isFocusOwner()
                        ? BRAND_BLUE : new Color(205, 214, 228);
                g2.setColor(line);
                g2.drawRoundRect(x, y, width - 1, height - 1, 12, 12);
            } finally {
                g2.dispose();
            }
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(8, 10, 8, 10);
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(8, 10, 8, 10);
            return insets;
        }
    }
}
