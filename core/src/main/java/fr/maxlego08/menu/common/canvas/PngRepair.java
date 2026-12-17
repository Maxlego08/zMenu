package fr.maxlego08.menu.common.canvas;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Rewrites a PNG whose checksums are wrong but whose data is whole, as ItemsAdder protects the textures of its
 * pack: the client's decoder ignores chunk CRCs and the zlib checksum, Java's refuses them. The image data is
 * inflated without its checksum and written again with correct ones; nothing else changes.
 */
final class PngRepair {

    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final int MAX_SIZE = 64 << 20;

    private PngRepair() {
    }

    /**
     * @param bytes The bytes of a PNG.
     * @return The same PNG with correct checksums, or null when the bytes are not a PNG or its data is broken.
     */
    static byte @Nullable [] repair(byte @NotNull [] bytes) {
        if (bytes.length < SIGNATURE.length || !Arrays.equals(Arrays.copyOf(bytes, SIGNATURE.length), SIGNATURE)) return null;
        try {
            DataInputStream input = new DataInputStream(new ByteArrayInputStream(bytes, SIGNATURE.length, bytes.length - SIGNATURE.length));
            ByteArrayOutputStream before = new ByteArrayOutputStream();
            ByteArrayOutputStream after = new ByteArrayOutputStream();
            ByteArrayOutputStream compressed = new ByteArrayOutputStream();
            boolean data = false;
            boolean end = false;
            while (!end && input.available() >= 12) {
                int length = input.readInt();
                if (length < 0 || length > input.available() - 8) return null;
                byte[] type = new byte[4];
                input.readFully(type);
                byte[] content = new byte[length];
                input.readFully(content);
                input.readInt();
                String name = new String(type, StandardCharsets.US_ASCII);
                if (name.equals("IDAT")) {
                    compressed.write(content);
                    data = true;
                } else {
                    chunk(data ? after : before, type, content);
                    end = name.equals("IEND");
                }
            }
            if (!data || !end) return null;
            byte[] raw = inflate(compressed.toByteArray());
            if (raw == null) return null;
            ByteArrayOutputStream output = new ByteArrayOutputStream(bytes.length);
            output.write(SIGNATURE);
            output.write(before.toByteArray());
            chunk(output, "IDAT".getBytes(StandardCharsets.US_ASCII), deflate(raw));
            output.write(after.toByteArray());
            return output.toByteArray();
        } catch (IOException exception) {
            return null;
        }
    }

    private static byte @Nullable [] inflate(byte @NotNull [] zlib) {
        if (zlib.length < 2) return null;
        Inflater inflater = new Inflater(true);
        try {
            inflater.setInput(zlib, 2, zlib.length - 2);
            ByteArrayOutputStream output = new ByteArrayOutputStream(zlib.length * 4);
            byte[] buffer = new byte[8192];
            while (!inflater.finished()) {
                int count = inflater.inflate(buffer);
                if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) return null;
                output.write(buffer, 0, count);
                if (output.size() > MAX_SIZE) return null;
            }
            return output.toByteArray();
        } catch (DataFormatException exception) {
            return null;
        } finally {
            inflater.end();
        }
    }

    private static byte @NotNull [] deflate(byte @NotNull [] raw) {
        Deflater deflater = new Deflater();
        try {
            deflater.setInput(raw);
            deflater.finish();
            ByteArrayOutputStream output = new ByteArrayOutputStream(raw.length / 2 + 64);
            byte[] buffer = new byte[8192];
            while (!deflater.finished()) output.write(buffer, 0, deflater.deflate(buffer));
            return output.toByteArray();
        } finally {
            deflater.end();
        }
    }

    private static void chunk(@NotNull ByteArrayOutputStream output, byte @NotNull [] type, byte @NotNull [] content) throws IOException {
        DataOutputStream stream = new DataOutputStream(output);
        stream.writeInt(content.length);
        stream.write(type);
        stream.write(content);
        CRC32 crc = new CRC32();
        crc.update(type);
        crc.update(content);
        stream.writeInt((int) crc.getValue());
    }
}
