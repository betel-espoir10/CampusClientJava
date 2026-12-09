package com.campus.client.config;


// Raised when a client configuration value is invalid.
public class ClientConfigurationException extends RuntimeException{

    public ClientConfigurationException(String message) {
        super(message);
    }

    public ClientConfigurationException(
            String message, Throwable cause) {
        super(message, cause);
    }
}
