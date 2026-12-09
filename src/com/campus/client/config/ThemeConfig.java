package com.campus.client.config;


// Stores theme availability and the currently selected theme.
public final class ThemeConfig {

    public enum Availability {
        BOTH,
        LIGHT_ONLY,
        DARK_ONLY
    }

    public enum Theme {
        LIGHT,
        DARK
    }

    private final Availability availability;
    private Theme currentTheme;

    public ThemeConfig() {
        this(Availability.BOTH, Theme.LIGHT);
    }

    public ThemeConfig(
            Availability availability,
            Theme initialTheme) {

        if (availability == null || initialTheme == null) {
            throw new IllegalArgumentException(
                    "Theme settings must not be null.");
        }

        if (availability == Availability.LIGHT_ONLY
                && initialTheme != Theme.LIGHT) {
            throw new IllegalArgumentException(
                    "LIGHT_ONLY requires the LIGHT theme.");
        }

        if (availability == Availability.DARK_ONLY
                && initialTheme != Theme.DARK) {
            throw new IllegalArgumentException(
                    "DARK_ONLY requires the DARK theme.");
        }

        this.availability = availability;
        this.currentTheme = initialTheme;
    }

    public synchronized Theme getCurrentTheme() {
        return currentTheme;
    }

    public Availability getAvailability() {
        return availability;
    }

    public synchronized Theme toggleTheme() {

        if (availability != Availability.BOTH) {
            return currentTheme;
        }

        currentTheme = currentTheme == Theme.LIGHT
                ? Theme.DARK
                : Theme.LIGHT;

        return currentTheme;
    }

    public synchronized void setCurrentTheme(Theme theme) {

        if (theme == null) {
            throw new IllegalArgumentException(
                    "Theme must not be null.");
        }

        if (availability == Availability.LIGHT_ONLY
                && theme != Theme.LIGHT) {
            throw new IllegalStateException(
                    "Dark theme is disabled.");
        }

        if (availability == Availability.DARK_ONLY
                && theme != Theme.DARK) {
            throw new IllegalStateException(
                    "Light theme is disabled.");
        }

        currentTheme = theme;
    }

    public boolean canSwitchTheme() {
        return availability == Availability.BOTH;
    }
}
