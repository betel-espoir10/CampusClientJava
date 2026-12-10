package com.campus.client.service;


import com.campus.client.network.ServerRequestException;
import com.campus.client.protocol.NetworkResponse;
import com.fasterxml.jackson.databind.JsonNode;

// Shared validation for structured responses received from CampusServer.
final class ServerResponseSupport {

    private ServerResponseSupport() { }

    static JsonNode requireData(NetworkResponse response) {
        if (response == null) {
            throw new IllegalStateException("CampusServer returned no response.");
        }
        if (!response.isSuccess()) {
            throw new ServerRequestException(
                    response.getCode(), response.getMessage(), response.getRequestId());
        }
        JsonNode data = response.getData();
        if (data == null || data.isNull()) {
            throw new IllegalStateException(
                    "CampusServer returned an empty data payload for a successful request.");
        }
        return data;
    }
}
