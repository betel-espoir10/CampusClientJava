package com.campus.client.presentation.frame;


import com.campus.client.config.ThemeConfig;
import com.campus.client.controller.StudentRegistrationController;
import com.campus.client.model.User;
import com.campus.client.presentation.UiTheme;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Arrays;
import java.util.function.Consumer;

// Collects the fields required for public student registration.
public final class RegistrationFrame extends JFrame {

    private final StudentRegistrationController registrationController;
    private final Consumer<User> onRegistrationSucceeded;
    private final Runnable onBack;
    private final Runnable onClose;
    private final ThemeConfig themeConfig;

    private final JTextField fullNameField = new JTextField();
    private final JTextField usernameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmPasswordField = new JPasswordField();

    private final JToggleButton showPasswordButton = new JToggleButton("Show");
    private final JToggleButton showConfirmationButton = new JToggleButton("Show");
    private final JButton submitButton = new JButton("Create student account");
    private final JButton backButton = new JButton("Back to sign in");
    private final JButton themeButton = new JButton("Dark mode");
    private final JLabel statusLabel = new JLabel(" ");
    private final JPanel root = new JPanel(new BorderLayout());
    private final JPanel formArea = new JPanel(new GridBagLayout());
    private final JPanel formCard = new JPanel();
    private final JLabel titleLabel = new JLabel("Create your account");
    private final JLabel subtitleLabel = new JLabel("Join your campus community in a few simple steps.");
    private final JLabel brandLabel = new JLabel("CAMPUSCONNECT");
    private final HeroPanel heroPanel = new HeroPanel();
    private boolean busy;

    public RegistrationFrame(StudentRegistrationController controller,
                             Consumer<User> onRegistrationSucceeded,
                             Runnable onBack, Runnable onClose,
                             ThemeConfig themeConfig) {
        super("CampusConnect | Student registration");

        if (controller == null || onRegistrationSucceeded == null || onBack == null
                || onClose == null || themeConfig == null) {
            throw new IllegalArgumentException("RegistrationFrame dependencies are required.");
        }

        this.registrationController = controller;
        this.onRegistrationSucceeded = onRegistrationSucceeded;
        this.onBack = onBack;
        this.onClose = onClose;
        this.themeConfig = themeConfig;

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                if (!busy) RegistrationFrame.this.onClose.run();
            }
        });

        buildInterface();
        setMinimumSize(new Dimension(900, 680));
        setSize(1080, 760);
        setLocationRelativeTo(null);
        applyTheme();
    }

    private void buildInterface() {
        root.add(heroPanel, BorderLayout.WEST);
        root.add(buildFormArea(), BorderLayout.CENTER);
        setContentPane(root);

        submitButton.addActionListener(event -> submitRegistration());
        backButton.addActionListener(event -> {
            if (!busy) onBack.run();
        });
        themeButton.addActionListener(event -> {
            if (!busy && themeConfig.canSwitchTheme()) {
                themeConfig.toggleTheme();
                applyTheme();
            }
        });

        showPasswordButton.addActionListener(event -> togglePasswordVisibility(
                passwordField, showPasswordButton));
        showConfirmationButton.addActionListener(event -> togglePasswordVisibility(
                confirmPasswordField, showConfirmationButton));

        fullNameField.addActionListener(event -> usernameField.requestFocusInWindow());
        usernameField.addActionListener(event -> emailField.requestFocusInWindow());
        emailField.addActionListener(event -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(event -> confirmPasswordField.requestFocusInWindow());
        confirmPasswordField.addActionListener(event -> submitRegistration());
        getRootPane().setDefaultButton(submitButton);
    }

    private JPanel buildFormArea() {
        formArea.setBorder(new EmptyBorder(22, 34, 22, 34));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topBar.setOpaque(false);
        themeButton.setFocusPainted(false);
        themeButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        topBar.add(themeButton);

        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBorder(new EmptyBorder(24, 32, 24, 32));
        formCard.setPreferredSize(new Dimension(500, 610));
        formCard.setMaximumSize(new Dimension(500, 640));

        brandLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 30));
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));

        addLeftAligned(formCard, brandLabel);
        formCard.add(Box.createVerticalStrut(12));
        addLeftAligned(formCard, titleLabel);
        formCard.add(Box.createVerticalStrut(6));
        addLeftAligned(formCard, subtitleLabel);
        formCard.add(Box.createVerticalStrut(20));

        addTextField("FULL NAME", fullNameField);
        formCard.add(Box.createVerticalStrut(12));
        addTextField("USERNAME", usernameField);
        formCard.add(Box.createVerticalStrut(12));
        addTextField("EMAIL ADDRESS", emailField);
        formCard.add(Box.createVerticalStrut(12));
        addPasswordField("PASSWORD", passwordField, showPasswordButton);
        formCard.add(Box.createVerticalStrut(12));
        addPasswordField("CONFIRM PASSWORD", confirmPasswordField, showConfirmationButton);
        formCard.add(Box.createVerticalStrut(20));

        submitButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        submitButton.setPreferredSize(new Dimension(420, 46));
        submitButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        submitButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitButton.setFocusPainted(false);
        submitButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        formCard.add(submitButton);
        formCard.add(Box.createVerticalStrut(10));

        backButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        backButton.setPreferredSize(new Dimension(420, 42));
        backButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        backButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        backButton.setFocusPainted(false);
        backButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        formCard.add(backButton);
        formCard.add(Box.createVerticalStrut(12));

        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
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

    private void addTextField(String labelText, JTextField field) {
        JLabel label = createFieldLabel(labelText);
        field.setFont(new Font("SansSerif", Font.PLAIN, 13));
        field.setPreferredSize(new Dimension(420, 42));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        field.setBorder(new RoundedFieldBorder());
        field.setMargin(new Insets(0, 12, 0, 12));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        formCard.add(label);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(field);
    }

    private void addPasswordField(String labelText, JPasswordField field,
                                  JToggleButton visibilityButton) {
        JLabel label = createFieldLabel(labelText);
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        row.setPreferredSize(new Dimension(420, 42));
        row.setBorder(new RoundedFieldBorder());

        field.setFont(new Font("SansSerif", Font.PLAIN, 13));
        field.setBorder(new EmptyBorder(0, 12, 0, 4));
        field.setEchoChar('\u2022');
        visibilityButton.setFont(new Font("SansSerif", Font.BOLD, 10));
        visibilityButton.setBorder(new EmptyBorder(0, 8, 0, 12));
        visibilityButton.setFocusPainted(false);
        visibilityButton.setContentAreaFilled(false);
        visibilityButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.add(field, BorderLayout.CENTER);
        row.add(visibilityButton, BorderLayout.EAST);

        formCard.add(label);
        formCard.add(Box.createVerticalStrut(6));
        formCard.add(row);
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 10));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void togglePasswordVisibility(JPasswordField field, JToggleButton button) {
        boolean visible = button.isSelected();
        field.setEchoChar(visible ? (char) 0 : '\u2022');
        button.setText(visible ? "Hide" : "Show");
        field.requestFocusInWindow();
    }

    private void addLeftAligned(JPanel parent, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(component);
    }

    private void submitRegistration() {
        if (busy) return;

        char[] password = passwordField.getPassword();
        char[] confirmation = confirmPasswordField.getPassword();

        if (password.length == 0 || confirmation.length == 0) {
            clearPasswords(password, confirmation);
            setStatus("Enter and confirm your password to continue.", true);
            (password.length == 0 ? passwordField : confirmPasswordField).requestFocusInWindow();
            return;
        }
        if (!Arrays.equals(password, confirmation)) {
            clearPasswords(password, confirmation);
            setStatus("The passwords do not match. Please try again.", true);
            confirmPasswordField.requestFocusInWindow();
            return;
        }

        setBusy(true);
        setStatus("Creating your student account securely...", false);
        registrationController.register(fullNameField.getText(), usernameField.getText(),
                emailField.getText(), password).whenComplete((user, error) ->
                SwingUtilities.invokeLater(() -> {
                    clearPasswords(password, confirmation);
                    passwordField.setText("");
                    confirmPasswordField.setText("");
                    setBusy(false);
                    if (error != null) {
                        setStatus("Registration failed: " + safeMessage(error), true);
                    } else {
                        onRegistrationSucceeded.accept(user);
                    }
                }));
    }

    private void clearPasswords(char[] password, char[] confirmation) {
        Arrays.fill(password, '\0');
        Arrays.fill(confirmation, '\0');
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        submitButton.setEnabled(!busy);
        backButton.setEnabled(!busy);
        fullNameField.setEnabled(!busy);
        usernameField.setEnabled(!busy);
        emailField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        confirmPasswordField.setEnabled(!busy);
        showPasswordButton.setEnabled(!busy);
        showConfirmationButton.setEnabled(!busy);
        themeButton.setEnabled(!busy && themeConfig.canSwitchTheme());
    }

    private void setStatus(String message, boolean warning) {
        statusLabel.setText("<html><div style='width:390px'>" + escapeHtml(message) + "</div></html>");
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
                new EmptyBorder(24, 32, 24, 32)));

        brandLabel.setForeground(UiTheme.primary(themeConfig));
        titleLabel.setForeground(foreground);
        subtitleLabel.setForeground(muted);
        themeButton.setText(dark ? "Light mode" : "Dark mode");
        themeButton.setForeground(foreground);
        themeButton.setBackground(surface);
        themeButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border), new EmptyBorder(8, 14, 8, 14)));

        styleTextField(fullNameField, foreground, dark);
        styleTextField(usernameField, foreground, dark);
        styleTextField(emailField, foreground, dark);
        styleTextField(passwordField, foreground, dark);
        styleTextField(confirmPasswordField, foreground, dark);
        showPasswordButton.setForeground(UiTheme.primary(themeConfig));
        showConfirmationButton.setForeground(UiTheme.primary(themeConfig));

        submitButton.setBackground(UiTheme.primary(themeConfig));
        submitButton.setForeground(Color.WHITE);
        submitButton.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        submitButton.setOpaque(true);

        backButton.setBackground(dark ? new Color(42, 55, 76) : new Color(239, 244, 252));
        backButton.setForeground(UiTheme.primary(themeConfig));
        backButton.setBorder(BorderFactory.createLineBorder(border));
        backButton.setOpaque(true);
        heroPanel.repaint();
        repaint();
    }

    private void styleTextField(JTextField field, Color foreground, boolean dark) {
        field.setBackground(dark ? new Color(24, 34, 52) : Color.WHITE);
        field.setForeground(foreground);
        field.setCaretColor(foreground);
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

    /** Paints the same branded gradient panel used by the sign-in screen. */
    private final class HeroPanel extends JPanel {
        private static final Color BRAND_NAVY = new Color(15, 35, 75);

        private HeroPanel() {
            setPreferredSize(new Dimension(360, 700));
            setMinimumSize(new Dimension(300, 0));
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
                g2.setPaint(new GradientPaint(0, 0, start, getWidth(), getHeight(), end));
                g2.fillRect(0, 0, getWidth(), getHeight());

                g2.setColor(new Color(255, 255, 255, 22));
                g2.fillOval(getWidth() - 155, -95, 280, 280);
                g2.fillOval(-115, getHeight() - 205, 300, 300);

                int left = 38;
                g2.setColor(new Color(255, 255, 255, 235));
                g2.setFont(new Font("SansSerif", Font.BOLD, 14));
                g2.drawString("CAMPUSCONNECT", left, 58);
                g2.setColor(new Color(255, 255, 255, 170));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
                g2.drawString("CAMPUS COMMUNICATION PLATFORM", left, 79);

                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 31));
                drawWrapped(g2, "Start your campus journey.", left,
                        Math.max(205, getHeight() / 2 - 55), 275, 40);

                g2.setColor(new Color(255, 255, 255, 205));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
                drawWrapped(g2, "Create your student account to connect, collaborate and stay informed within your university.",
                        left, Math.max(315, getHeight() / 2 + 55), 275, 23);

                g2.setColor(new Color(255, 255, 255, 195));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g2.drawString("SECURE  •  PRIVATE  •  CONNECTED", left, getHeight() - 42);
            } finally {
                g2.dispose();
            }
        }

        private void drawWrapped(Graphics2D g2, String text, int x, int y,
                                 int maxWidth, int lineHeight) {
            for (String paragraph : text.split("\\n")) {
                StringBuilder line = new StringBuilder();
                for (String word : paragraph.split(" ")) {
                    String candidate = line.length() == 0 ? word : line + " " + word;
                    if (g2.getFontMetrics().stringWidth(candidate) > maxWidth && line.length() > 0) {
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

    /** Draws a rounded outline while preserving native Swing text editing behavior. */
    private final class RoundedFieldBorder extends AbstractBorder {
        @Override
        public void paintBorder(Component component, Graphics graphics,
                                int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(component.isFocusOwner()
                        ? UiTheme.primary(themeConfig) : UiTheme.borderColor(themeConfig));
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
