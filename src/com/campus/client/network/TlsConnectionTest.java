package com.campus.client.network;


import com.campus.client.config.ClientConfig;
import com.campus.client.core.AppContext;
import com.campus.client.protocol.NetworkResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.concurrent.TimeUnit;

//  Integration test for the persistent TLS 1.3 connection.
public final class TlsConnectionTest {

    private TlsConnectionTest() {
    }

    public static void main(String[] args) {

        ClientConfig config = ClientConfig.fromEnvironment();
        AppContext context = new AppContext(config);
        ObjectMapper mapper = new ObjectMapper();

        CampusServerConnection connection =
                new CampusServerConnection(
                        config,
                        context,
                        mapper,
                        new ConnectionListener() {

                            @Override
                            public void onConnected() {
                                System.out.println(
                                        "[PASS] Secure connection established.");
                            }

                            @Override
                            public void onDisconnected(String reason) {
                                System.out.println(
                                        "[INFO] Disconnected: " + reason);
                            }

                            @Override
                            public void onError(Throwable error) {
                                System.err.println(
                                        "[ERROR] " + error.getMessage());
                            }
                        });

        try {
            // Establish the persistent TLS connection.
            connection.connect();

            String protocol = connection.getNegotiatedProtocol();

            if (!"TLSv1.3".equals(protocol)) {
                throw new AssertionError(
                        "Expected TLS 1.3 but received: " + protocol);
            }

            System.out.println(
                    "[PASS] TLS protocol: " + protocol);

            // Send a real PING request to CampusServer.
            NetworkResponse response = connection
                    .sendRequest("PING", mapper.createObjectNode())
                    .get(15, TimeUnit.SECONDS);

            if (!response.isSuccess()) {
                throw new AssertionError(
                        "PING rejected: " + response.getCode()
                                + " - " + response.getMessage());
            }

            System.out.println(
                    "[PASS] Server PING response received.");

            System.out.println("Response code: " + response.getCode());
            System.out.println("Response message: " + response.getMessage());

            System.out.println(
                    "ALL TLS CONNECTION TESTS PASSED.");

        } catch (Exception exception) {

            System.err.println(
                    "[FAIL] TLS integration test failed.");

            exception.printStackTrace();

        } finally {
            connection.close();
        }
    }
}
