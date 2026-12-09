package com.campus.client.core;


//  Represents the lifecycle state of CampusClient.
public enum AppState {

    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    AUTHENTICATED,
    CLOSING,
    CLOSED
}
