package com.campus.client.presentation;


import com.campus.client.config.ThemeConfig;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

// Centralizes the visual palette used by all CampusClient windows.
public final class UiTheme {

    public static final Color LIGHT_BACKGROUND = new Color(238, 242, 248);
    public static final Color LIGHT_SURFACE = Color.WHITE;
    public static final Color LIGHT_TEXT = new Color(23, 35, 56);
    public static final Color LIGHT_MUTED = new Color(76, 91, 112);
    public static final Color LIGHT_PRIMARY = new Color(30, 91, 210);
    public static final Color LIGHT_BORDER = new Color(207, 216, 229);

    public static final Color DARK_BACKGROUND = new Color(12, 21, 39);
    public static final Color DARK_SURFACE = new Color(23, 35, 56);
    public static final Color DARK_TEXT = new Color(243, 244, 246);
    public static final Color DARK_MUTED = new Color(181, 193, 210);
    public static final Color DARK_PRIMARY = new Color(104, 166, 255);
    public static final Color DARK_BORDER = new Color(64, 82, 109);

    private UiTheme() { }

    public static boolean isDark(ThemeConfig config) {
        return config.getCurrentTheme() == ThemeConfig.Theme.DARK;
    }

    public static Color background(ThemeConfig config) {
        return isDark(config) ? DARK_BACKGROUND : LIGHT_BACKGROUND;
    }

    public static Color surface(ThemeConfig config) {
        return isDark(config) ? DARK_SURFACE : LIGHT_SURFACE;
    }

    public static Color text(ThemeConfig config) {
        return isDark(config) ? DARK_TEXT : LIGHT_TEXT;
    }

    public static Color muted(ThemeConfig config) {
        return isDark(config) ? DARK_MUTED : LIGHT_MUTED;
    }

    public static Color primary(ThemeConfig config) {
        return isDark(config) ? DARK_PRIMARY : LIGHT_PRIMARY;
    }

    public static Color borderColor(ThemeConfig config) {
        return isDark(config) ? DARK_BORDER : LIGHT_BORDER;
    }

    public static Border cardBorder(ThemeConfig config) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor(config)),
                BorderFactory.createEmptyBorder(26, 28, 26, 28));
    }

    public static void styleRoot(JComponent component, ThemeConfig config) {
        component.setBackground(background(config));
        component.setForeground(text(config));
        component.setOpaque(true);
    }

    public static void applyLookAndFeelDefaults(ThemeConfig config) {
        Color bg = background(config);
        Color surface = surface(config);
        Color foreground = text(config);
        Color muted = muted(config);
        Color primary = primary(config);

        UIManager.put("Panel.background", bg);
        UIManager.put("Label.font", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("Button.font", new Font("Segoe UI", Font.BOLD, 13));
        UIManager.put("TextField.font", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("PasswordField.font", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("TextArea.font", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("List.font", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("Table.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Table.rowHeight", 30);
        UIManager.put("OptionPane.background", surface);
        UIManager.put("OptionPane.messageForeground", foreground);
        UIManager.put("Label.foreground", foreground);
        UIManager.put("TextField.background", surface);
        UIManager.put("TextField.foreground", foreground);
        UIManager.put("TextField.caretForeground", foreground);
        UIManager.put("PasswordField.background", surface);
        UIManager.put("PasswordField.foreground", foreground);
        UIManager.put("PasswordField.caretForeground", foreground);
        UIManager.put("Button.background", surface);
        UIManager.put("Button.foreground", foreground);
        UIManager.put("ComboBox.background", surface);
        UIManager.put("ComboBox.foreground", foreground);
        UIManager.put("ScrollPane.background", bg);
        UIManager.put("TitledBorder.titleColor", muted);
        UIManager.put("Component.focusColor", primary);
    }
}
