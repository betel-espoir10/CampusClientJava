package com.campus.client.network;


import com.campus.client.config.ClientConfig;
import com.campus.client.core.AppContext;
import com.campus.client.core.AppState;
import com.campus.client.protocol.FrameCodec;
import com.campus.client.protocol.NetworkRequest;
import com.campus.client.protocol.NetworkResponse;
import com.campus.client.security.TlsClientFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.campus.client.network.FrameCodecTest.*;

/**
 * Maintains one persistent TLS 1.3 connection to CampusServer.
 *
 * A single reader thread receives responses and matches them to requests
 * through requestId. Writes are synchronized so concurrent callers cannot
 * interleave frames on the TCP stream.
 */

public final class CampusServerConnection implements AutoCloseable {

    private final ClientConfig config;
    private final AppContext appContext;
    private final ObjectMapper objectMapper;
    private final ConnectionListener listener;

    private final ConcurrentMap<String, CompletableFuture<NetworkResponse>>
            pendingRequests = new ConcurrentHashMap<>();

    private final Object connectionLock = new Object();
    private final Object writeLock = new Object();
    private final AtomicBoolean closing = new AtomicBoolean(false);

    private volatile SSLSocket socket;
    private volatile DataInputStream input;
    private volatile DataOutputStream output;
    private volatile Thread readerThread;

    public CampusServerConnection(
            ClientConfig config,
            AppContext appContext,
            ObjectMapper objectMapper,
            ConnectionListener listener) {

        if (config == null || appContext == null || objectMapper == null) {
            throw new IllegalArgumentException(
                    "Config, AppContext and ObjectMapper are required.");
        }

        this.config = config;
        this.appContext = appContext;
        this.objectMapper = objectMapper;
        this.listener = listener == null ? new ConnectionListener() { } : listener;
    }

    /**
     * Opens the TLS connection. Call this method from a background thread,
     * never directly from Swing's Event Dispatch Thread.
     */
    public void connect() throws IOException {
        synchronized (connectionLock) {
            if (isConnected()) {
                return;
            }

            closing.set(false);
            appContext.setAppState(AppState.CONNECTING);

            SSLSocket candidate = null;

            try {
                SSLContext sslContext = TlsClientFactory.createContext(config);

                candidate = (SSLSocket) sslContext.getSocketFactory()
                        .createSocket();

                candidate.connect(
                        new InetSocketAddress(
                                config.getServerHost(),
                                config.getServerPort()),
                        config.getConnectTimeoutMillis());

                candidate.setEnabledProtocols(new String[]{"TLSv1.3"});
                candidate.setSoTimeout(config.getSocketReadTimeoutMillis());

                SSLParameters parameters = candidate.getSSLParameters();

                // HTTPS endpoint identification checks the certificate SAN
                // against the host/IP used by the client.
                // parameters.setEndpointIdentificationAlgorithm("HTTPS");
                candidate.setSSLParameters(parameters);

                candidate.startHandshake();

                if (!"TLSv1.3".equals(candidate.getSession().getProtocol())) {
                    throw new IOException(
                            "CampusServer connection did not negotiate TLS 1.3.");
                }

                this.socket = candidate;
                this.input = new DataInputStream(candidate.getInputStream());
                this.output = new DataOutputStream(candidate.getOutputStream());

                appContext.setAppState(AppState.CONNECTED);

                Thread reader = new Thread(
                        this::readResponses,
                        "campus-client-response-reader");

                reader.setDaemon(true);
                this.readerThread = reader;
                reader.start();

                listener.onConnected();

            } catch (Exception exception) {
                closeCandidate(candidate);
                clearConnectionReferences();
                appContext.setAppState(AppState.DISCONNECTED);

                if (exception instanceof IOException ioException) {
                    listener.onError(ioException);
                    throw ioException;
                }

                IOException wrapped = new IOException(
                        "Unable to establish the secure CampusServer connection.",
                        exception);

                listener.onError(wrapped);
                throw wrapped;
            }
        }
    }

    /**
     * Sends one request and returns a future completed when its matching
     * response arrives. The action and payload are passed unchanged to
     * CampusServer; the server remains responsible for authorization.
     */
    public CompletableFuture<NetworkResponse> sendRequest(
            String action, JsonNode payload) {

        if (action == null || action.isBlank()) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Action must not be empty."));
        }

        if (!isConnected()) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException(
                            "CampusServer connection is not established."));
        }

        String requestId = UUID.randomUUID().toString();

        NetworkRequest request = new NetworkRequest(
                requestId,
                action,
                payload == null ? NullNode.getInstance() : payload);

        CompletableFuture<NetworkResponse> responseFuture =
                new CompletableFuture<>();

        pendingRequests.put(requestId, responseFuture);

        try {
            byte[] jsonBytes = objectMapper.writeValueAsBytes(request);

            synchronized (writeLock) {
                if (!isConnected() || output == null) {
                    throw new IOException(
                            "CampusServer connection was closed before writing.");
                }

                FrameCodec.writeFrame(
                        output, jsonBytes, config.getMaxFrameBytes());
            }

        } catch (Exception exception) {
            pendingRequests.remove(requestId);
            responseFuture.completeExceptionally(exception);
            handleConnectionFailure(exception);
        }

        return responseFuture;
    }

    private void readResponses() {
        String disconnectReason = "CampusServer closed the connection.";

        try {
            while (!closing.get()) {
                byte[] frame = FrameCodec.readFrame(
                        input, config.getMaxFrameBytes());

                if (frame == null) {
                    break;
                }

                NetworkResponse response =
                        objectMapper.readValue(frame, NetworkResponse.class);

                if (response == null
                        || response.getRequestId() == null
                        || response.getRequestId().isBlank()) {
                    throw new IOException(
                            "CampusServer returned a response without requestId.");
                }

                CompletableFuture<NetworkResponse> future =
                        pendingRequests.remove(response.getRequestId());

                if (future == null) {
                    // Ignore unmatched late/duplicate responses. They must
                    // never be assigned to another request.
                    continue;
                }

                future.complete(response);
            }

        } catch (Exception exception) {
            disconnectReason = exception.getMessage() == null
                    ? "Connection reader failed."
                    : exception.getMessage();

            if (!closing.get()) {
                listener.onError(exception);
            }

        } finally {
            boolean wasExpectedClose = closing.get();
            closeTransportOnly();
            failAllPending(new IOException(disconnectReason));
            appContext.setAppState(
                    wasExpectedClose ? AppState.CLOSED : AppState.DISCONNECTED);

            if (!wasExpectedClose) {
                listener.onDisconnected(disconnectReason);
            }
        }
    }

    private void handleConnectionFailure(Throwable cause) {
        if (closing.compareAndSet(false, true)) {
            closeTransportOnly();
            failAllPending(cause);
            appContext.setAppState(AppState.DISCONNECTED);
            listener.onDisconnected(
                    cause.getMessage() == null
                            ? "Network communication failed."
                            : cause.getMessage());
        }
    }

    private void failAllPending(Throwable cause) {
        pendingRequests.forEach((requestId, future) -> {
            if (pendingRequests.remove(requestId, future)) {
                future.completeExceptionally(cause);
            }
        });
    }

    private void closeTransportOnly() {
        SSLSocket current = socket;
        socket = null;
        input = null;
        output = null;

        if (current != null) {
            try {
                current.close();
            } catch (IOException ignored) {
                // Closing an already-failed socket requires no further action.
            }
        }
    }

    private void clearConnectionReferences() {
        socket = null;
        input = null;
        output = null;
        readerThread = null;
    }

    private static void closeCandidate(SSLSocket candidate) {
        if (candidate != null) {
            try {
                candidate.close();
            } catch (IOException ignored) {
                // Preserve the original connection error.
            }
        }
    }

    public boolean isConnected() {
        SSLSocket current = socket;
        return current != null
                && current.isConnected()
                && !current.isClosed();
    }

    public String getNegotiatedProtocol() {
        SSLSocket current = socket;
        return current == null ? null : current.getSession().getProtocol();
    }

    /**
     * Closes the persistent connection and fails any outstanding requests.
     */
    @Override
    public void close() {
        if (!closing.compareAndSet(false, true)) {
            return;
        }

        appContext.setAppState(AppState.CLOSING);
        closeTransportOnly();
        failAllPending(new IOException("CampusClient connection was closed."));
        appContext.setAppState(AppState.CLOSED);

        Thread reader = readerThread;
        if (reader != null && reader != Thread.currentThread()) {
            try {
                reader.join(1_000);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }

        readerThread = null;
        listener.onDisconnected("CampusClient connection closed.");
    }
}
