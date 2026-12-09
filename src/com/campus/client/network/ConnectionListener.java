package com.campus.client.network;


/**
 * Receives lifecycle events from the persistent server connection.
 *
 * Implementations that update Swing components must dispatch updates
 * to the Swing Event Dispatch Thread.
 */

public interface ConnectionListener {

    default void onConnected() {
    }

    default void onDisconnected(String reason) {
    }

    default void onError(Throwable error) {
    }
}
