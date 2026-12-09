package com.campus.client.protocol;


import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;

/**
        * Reads and writes CampusServer TCP frames.
        *
        * Frame format:
        * [4-byte signed big-endian payload length][UTF-8 JSON bytes]
        */
public final class FrameCodec {

    private FrameCodec() {
        // Utility class.
    }

    /**
     * Reads one complete frame.
     *
     * @return frame bytes, or null only when the peer cleanly closes the
     *         connection before sending any byte of a new frame header.
     */
    public static byte[] readFrame(
            DataInputStream input,
            int maximumFrameBytes) throws IOException {

        if (input == null) {
            throw new IllegalArgumentException("Input stream must not be null.");
        }
        validateMaximumFrameBytes(maximumFrameBytes);

        int firstByte = input.read();

        if (firstByte == -1) {
            return null;
        }

        final int length;

        try {
            length = (firstByte << 24)
                    | (input.readUnsignedByte() << 16)
                    | (input.readUnsignedByte() << 8)
                    | input.readUnsignedByte();
        } catch (EOFException exception) {
            throw new IOException(
                    "TCP frame header was truncated.", exception);
        }

        if (length < 1 || length > maximumFrameBytes) {
            throw new IOException("Invalid frame length: " + length);
        }

        byte[] frame = new byte[length];

        try {
            input.readFully(frame);
        } catch (EOFException exception) {
            throw new IOException(
                    "TCP frame payload was truncated.", exception);
        }

        return frame;
    }

    /**
     * Writes one frame using DataOutputStream's big-endian writeInt method.
     */
    public static void writeFrame(
            DataOutputStream output,
            byte[] payload,
            int maximumFrameBytes) throws IOException {

        if (output == null) {
            throw new IllegalArgumentException("Output stream must not be null.");
        }
        validateMaximumFrameBytes(maximumFrameBytes);

        if (payload == null
                || payload.length < 1
                || payload.length > maximumFrameBytes) {
            throw new IOException("Request frame has an invalid size.");
        }

        output.writeInt(payload.length);
        output.write(payload);
        output.flush();
    }

    private static void validateMaximumFrameBytes(int maximumFrameBytes) {
        if (maximumFrameBytes < 1) {
            throw new IllegalArgumentException(
                    "Maximum frame size must be positive.");
        }
    }
}
