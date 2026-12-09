package com.campus.client.network;


/**
 * Represents an unsuccessful application response returned by CampusServer.
 */

public final class ServerRequestException extends RuntimeException{

    private final String code;
    private final String requestId;

    public ServerRequestException(
            String code, String message, String requestId) {

        super(message == null ? "CampusServer rejected the request." : message);
        this.code = code;
        this.requestId = requestId;
    }

    public String getCode() {
        return code;
    }

    public String getRequestId() {
        return requestId;
    }
}
