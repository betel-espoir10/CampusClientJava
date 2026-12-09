package com.campus.client.protocol;


import com.fasterxml.jackson.databind.JsonNode;

/**
 * Represents one request using the exact CampusServer JSON contract.
 */

public final class NetworkRequest {

    private String requestId;
    private String action;
    private JsonNode payload;

    public NetworkRequest() {
        // Required by Jackson.
    }

    public NetworkRequest(String requestId, String action, JsonNode payload) {
        this.requestId = requestId;
        this.action = action;
        this.payload = payload;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public JsonNode getPayload() {
        return payload;
    }

    public void setPayload(JsonNode payload) {
        this.payload = payload;
    }
}
