package com.campus.client.presentation;


import com.campus.client.config.ThemeConfig;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

// Centralizes the visual palette used by all CampusClient windows.
public final class UiTheme {

    public static final Color LIGHT_BACKGROUND = new Color(245, 247, 251);
    public static final Color LIGHT_SURFACE = Color.WHITE;
    public static final Color LIGHT_TEXT = new Color(31, 41, 55);
    public static final Color LIGHT_MUTED = new Color(107, 114, 128);
    public static final Color LIGHT_PRIMARY = new Color(37, 99, 235);
    public static final Color LIGHT_BORDER = new Color(226, 232, 240);

    public static final Color DARK_BACKGROUND = new Color(17, 24, 39);
    public static final Color DARK_SURFACE = new Color(31, 41, 55);
    public static final Color DARK_TEXT = new Color(243, 244, 246);
    public static final Color DARK_MUTED = new Color(156, 163, 175);
    public static final Color DARK_PRIMARY = new Color(96, 165, 250);
    public static final Color DARK_BORDER = new Color(55, 65, 81);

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
                BorderFactory.createEmptyBorder(24, 28, 24, 28));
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
