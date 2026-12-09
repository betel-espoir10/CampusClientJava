package com.campus.client.network;


import com.campus.client.protocol.FrameCodec;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

// Standalone tests for the four-byte length-prefixed frame format.
public final class FrameCodecTest {

    private static final int MAX_FRAME_BYTES = 1_048_576;

    private FrameCodecTest() {
    }

    public static void main(String[] args) throws Exception {
        testWriteAndReadFrame();
        testCleanEndOfStream();
        testTruncatedHeader();
        testInvalidLength();
        testTruncatedPayload();

        System.out.println("ALL FRAME CODEC TESTS PASSED.");
    }

    private static void testWriteAndReadFrame() throws Exception {
        byte[] expected = "{\"action\":\"PING\"}"
                .getBytes(StandardCharsets.UTF_8);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        FrameCodec.writeFrame(
                new DataOutputStream(bytes), expected, MAX_FRAME_BYTES);

        byte[] encoded = bytes.toByteArray();

        int encodedLength = ((encoded[0] & 0xFF) << 24)
                | ((encoded[1] & 0xFF) << 16)
                | ((encoded[2] & 0xFF) << 8)
                | (encoded[3] & 0xFF);

        if (encodedLength != expected.length) {
            throw new AssertionError("Incorrect big-endian frame length.");
        }

        byte[] actual = FrameCodec.readFrame(
                new DataInputStream(new ByteArrayInputStream(encoded)),
                MAX_FRAME_BYTES);

        if (!Arrays.equals(expected, actual)) {
            throw new AssertionError("Frame payload did not round-trip.");
        }

        System.out.println("[PASS] Four-byte big-endian frame round-trip.");
    }

    private static void testCleanEndOfStream() throws Exception {
        byte[] result = FrameCodec.readFrame(
                new DataInputStream(new ByteArrayInputStream(new byte[0])),
                MAX_FRAME_BYTES);

        if (result != null) {
            throw new AssertionError("Clean EOF should return null.");
        }

        System.out.println("[PASS] Clean end-of-stream detection.");
    }

    private static void testTruncatedHeader() throws Exception {
        expectIOException(
                new byte[]{0, 0},
                "Truncated header must be rejected.");

        System.out.println("[PASS] Truncated frame header rejected.");
    }

    private static void testInvalidLength() throws Exception {
        expectIOException(
                new byte[]{0, 0, 0, 0},
                "Zero frame length must be rejected.");

        expectIOException(
                new byte[]{0, 16, 0, 1},
                "Oversized frame length must be rejected.");

        System.out.println("[PASS] Invalid and oversized frame lengths rejected.");
    }

    private static void testTruncatedPayload() throws Exception {
        expectIOException(
                new byte[]{0, 0, 0, 4, 65, 66},
                "Truncated payload must be rejected.");

        System.out.println("[PASS] Truncated frame payload rejected.");
    }

    private static void expectIOException(byte[] bytes, String message)
            throws Exception {

        try {
            FrameCodec.readFrame(
                    new DataInputStream(new ByteArrayInputStream(bytes)),
                    MAX_FRAME_BYTES);

            throw new AssertionError(message);

        } catch (IOException expected) {
            // Expected validation failure.
        }
    }
}
