package chat;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public final class Frames {
    /** Largest payload either side may send, in bytes. */
    public static final int MAX_FRAME = 4096;

    private Frames() { }

    public static final class FrameTooLarge extends IOException {
        public final long length;

        FrameTooLarge(long length) {
            super("frame of " + length + " bytes");
            this.length = length;
        }
    }

    /**
     * Reads one frame: a 4-byte big-endian unsigned length, then that many payload bytes.
     * Returns null when the stream ends cleanly between frames.
     * TCP is a byte stream (L30): one read() may return half a frame or two frames, so this keeps reading.
     */
    public static byte[] read(DataInputStream input) throws IOException {
        int first = input.read();
        if (first == -1) return null;
        long length = first;
        for (int i = 0; i < 3; i++) length = (length << 8) | input.readUnsignedByte();
        if (length > MAX_FRAME) throw new FrameTooLarge(length);
        byte[] payload = new byte[(int) length];
        input.readFully(payload);
        return payload;
    }

    public static byte[] encode(String text) {
        byte[] payload = text.getBytes(StandardCharsets.UTF_8);
        return ByteBuffer.allocate(4 + payload.length).putInt(payload.length).put(payload).array();
    }

    /** Strict UTF-8: null for malformed bytes instead of silently inserting U+FFFD. */
    public static String decodeUtf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString();
        } catch (CharacterCodingException e) {
            return null;
        }
    }
}
