package com.campus.client.protocol;


import com.fasterxml.jackson.databind.JsonNode;

/**
 * Represents one response using the exact CampusServer JSON contract.
 */

public final class NetworkResponse {

    private String requestId;
    private boolean success;
    private String code;
    private String message;
    private JsonNode data;

    public NetworkResponse() {
        // Required by Jackson.
    }

    public NetworkResponse(
            String requestId,
            boolean success,
            String code,
            String message,
            JsonNode data) {

        this.requestId = requestId;
        this.success = success;
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public JsonNode getData() {
        return data;
    }

    public void setData(JsonNode data) {
        this.data = data;
    }
}
