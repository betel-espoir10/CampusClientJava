package com.campus.client.security;


import com.campus.client.config.ClientConfig;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.Arrays;

/**
 * Creates a TLS 1.3 context using the trusted CampusServer certificate.
 *
 * No trust-all TrustManager is used. Certificate and hostname validation
 * remain enabled.
 */

public final class TlsClientFactory {

    private TlsClientFactory() {
        // Utility class.
    }

    public static SSLContext createContext(ClientConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("ClientConfig must not be null.");
        }

        char[] password = config.getTrustStorePassword();

        try {
            Path trustStorePath = Path.of(config.getTrustStorePath());

            if (!Files.isRegularFile(trustStorePath)) {
                throw new IllegalStateException(
                        "Client truststore was not found: " + trustStorePath);
            }

            KeyStore trustStore = KeyStore.getInstance("PKCS12");

            try (InputStream input = Files.newInputStream(trustStorePath)) {
                trustStore.load(input, password);
            }

            TrustManagerFactory trustManagers =
                    TrustManagerFactory.getInstance(
                            TrustManagerFactory.getDefaultAlgorithm());

            trustManagers.init(trustStore);

            SSLContext context = SSLContext.getInstance("TLSv1.3");
            context.init(null, trustManagers.getTrustManagers(), null);

            return context;

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to initialize TLS 1.3. Verify the client truststore "
                            + "path, password and trusted server certificate.",
                    exception);
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
