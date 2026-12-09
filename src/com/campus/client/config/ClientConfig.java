package com.campus.client.config;


/**
 * Holds client-side connection settings.
 *
 * Configuration values are read from environment variables.
 */
public final class ClientConfig {

    public static final int DEFAULT_MAX_FRAME_BYTES = 1_048_576;

    private final String serverHost;
    private final int serverPort;
    private final int connectTimeoutMillis;
    private final int socketReadTimeoutMillis;
    private final int maxFrameBytes;
    private final String trustStorePath;
    private final char[] trustStorePassword;

    private ClientConfig(
            String serverHost,
            int serverPort,
            int connectTimeoutMillis,
            int socketReadTimeoutMillis,
            int maxFrameBytes,
            String trustStorePath,
            char[] trustStorePassword) {

        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.connectTimeoutMillis = connectTimeoutMillis;
        this.socketReadTimeoutMillis = socketReadTimeoutMillis;
        this.maxFrameBytes = maxFrameBytes;
        this.trustStorePath = trustStorePath;
        this.trustStorePassword = trustStorePassword.clone();
    }

    public static ClientConfig fromEnvironment() {

        String host = environmentOrDefault(
                "CAMPUS_SERVER_HOST", "127.0.0.1");

        int port = readInteger("CAMPUS_SERVER_PORT", 5000);

        int connectTimeout = readInteger(
                "CAMPUS_CLIENT_CONNECT_TIMEOUT_MS", 10_000);

        int socketTimeout = readInteger(
                "CAMPUS_CLIENT_SOCKET_TIMEOUT_MS", 900_000);

        int maxFrameBytes = readInteger(
                "CAMPUS_CLIENT_MAX_FRAME_BYTES",
                DEFAULT_MAX_FRAME_BYTES);

        String trustStorePath = environmentOrDefault(
                "CAMPUS_CLIENT_TRUSTSTORE_PATH",
                "certs/campus-client-truststore.p12");

        String password = System.getenv().getOrDefault(
                "CAMPUS_CLIENT_TRUSTSTORE_PASSWORD", "");

        validate(host, port, connectTimeout,
                socketTimeout, maxFrameBytes);

        return new ClientConfig(
                host,
                port,
                connectTimeout,
                socketTimeout,
                maxFrameBytes,
                trustStorePath,
                password.toCharArray());
    }

    private static void validate(
            String host,
            int port,
            int connectTimeout,
            int socketTimeout,
            int maxFrameBytes) {

        if (host == null || host.isBlank()) {
            throw new ClientConfigurationException(
                    "CAMPUS_SERVER_HOST must not be empty.");
        }

        if (port < 1 || port > 65_535) {
            throw new ClientConfigurationException(
                    "CAMPUS_SERVER_PORT must be between 1 and 65535.");
        }

        if (connectTimeout < 1 || socketTimeout < 1) {
            throw new ClientConfigurationException(
                    "Timeout values must be positive.");
        }

        if (maxFrameBytes < 1
                || maxFrameBytes > DEFAULT_MAX_FRAME_BYTES) {
            throw new ClientConfigurationException(
                    "Maximum frame size must be between 1 and 1048576.");
        }
    }

    private static int readInteger(
            String variableName, int defaultValue) {

        String value = System.getenv(variableName);

        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            throw new ClientConfigurationException(
                    variableName + " must be a valid integer.",
                    exception);
        }
    }

    private static String environmentOrDefault(
            String variableName, String defaultValue) {

        String value = System.getenv(variableName);

        return value == null || value.isBlank()
                ? defaultValue
                : value.trim();
    }

    public String getServerHost() {
        return serverHost;
    }

    public int getServerPort() {
        return serverPort;
    }

    public int getConnectTimeoutMillis() {
        return connectTimeoutMillis;
    }

    public int getSocketReadTimeoutMillis() {
        return socketReadTimeoutMillis;
    }

    public int getMaxFrameBytes() {
        return maxFrameBytes;
    }

    public String getTrustStorePath() {
        return trustStorePath;
    }

    /**
     * Returns a defensive copy of the truststore password.
     */
    public char[] getTrustStorePassword() {
        return trustStorePassword.clone();
    }

    @Override
    public String toString() {
        return "ClientConfig{"
                + "serverHost='" + serverHost + '\''
                + ", serverPort=" + serverPort
                + ", connectTimeoutMillis=" + connectTimeoutMillis
                + ", socketReadTimeoutMillis=" + socketReadTimeoutMillis
                + ", maxFrameBytes=" + maxFrameBytes
                + ", trustStorePath='" + trustStorePath + '\''
                + ", trustStorePassword=[PROTECTED]"
                + '}';
    }
}
