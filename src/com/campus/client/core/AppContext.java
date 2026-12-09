package com.campus.client.core;


import com.campus.client.config.ClientConfig;
import com.campus.client.config.ThemeConfig;

// Holds application-wide objects shared by controllers and services.
public final class AppContext {

    private final ClientConfig clientConfig;
    private final ThemeConfig themeConfig;
    private final ClientSession clientSession;

    private volatile AppState appState;

    public AppContext(ClientConfig clientConfig) {

        if (clientConfig == null) {
            throw new IllegalArgumentException(
                    "ClientConfig must not be null.");
        }

        this.clientConfig = clientConfig;
        this.themeConfig = new ThemeConfig();
        this.clientSession = new ClientSession();
        this.appState = AppState.DISCONNECTED;
    }

    public ClientConfig getClientConfig() {
        return clientConfig;
    }

    public ThemeConfig getThemeConfig() {
        return themeConfig;
    }

    public ClientSession getClientSession() {
        return clientSession;
    }

    public AppState getAppState() {
        return appState;
    }

    public void setAppState(AppState appState) {

        if (appState == null) {
            throw new IllegalArgumentException(
                    "AppState must not be null.");
        }

        this.appState = appState;
    }
}
