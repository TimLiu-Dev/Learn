package chat;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;

class FramesTest {
    /** Hands out at most one byte per read(), like the worst-case TCP stream. */
    static final class Trickle extends InputStream {
        private final ByteArrayInputStream inner;

        Trickle(byte[] bytes) {
            inner = new ByteArrayInputStream(bytes);
        }

        @Override
        public int read() {
            return inner.read();
        }

        @Override
        public int read(byte[] b, int off, int len) {
            return len == 0 ? 0 : inner.read(b, off, 1);
        }
    }

    @Test
    void readsFramesThatArriveOneByteAtATime() throws Exception {
        byte[] two = ByteBuffer.allocate(64).put(Frames.encode("JOIN lobby")).put(Frames.encode("WHO lobby")).flip().array();
        var input = new DataInputStream(new Trickle(java.util.Arrays.copyOf(two, 4 + 10 + 4 + 9)));
        assertEquals("JOIN lobby", Frames.decodeUtf8(Frames.read(input)));
        assertEquals("WHO lobby", Frames.decodeUtf8(Frames.read(input)));
        assertNull(Frames.read(input), "a clean end of stream between frames");
    }

    @Test
    void theLengthIsUnsignedAndCapped() throws Exception {
        byte[] ok = ByteBuffer.allocate(4 + Frames.MAX_FRAME).putInt(Frames.MAX_FRAME).array();
        assertEquals(Frames.MAX_FRAME, Frames.read(new DataInputStream(new ByteArrayInputStream(ok))).length);
        assertThrows(Frames.FrameTooLarge.class,
            () -> Frames.read(new DataInputStream(new ByteArrayInputStream(new byte[] {0, 0, 0x10, 1}))));
        var e = assertThrows(Frames.FrameTooLarge.class,
            () -> Frames.read(new DataInputStream(new ByteArrayInputStream(new byte[] {(byte) 0x80, 0, 0, 0}))));
        assertEquals(2_147_483_648L, e.length);
    }

    @Test
    void strictUtf8() {
        assertNull(Frames.decodeUtf8(new byte[] {(byte) 0xC3, 0x28}));
        assertArrayEquals(new byte[] {0, 0, 0, 2, (byte) 0xC3, (byte) 0xA9}, Frames.encode("é"));
    }
}
