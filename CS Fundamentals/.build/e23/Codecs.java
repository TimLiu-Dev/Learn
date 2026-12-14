// Column encodings. (Java's source launcher finds classes by file name, so they nest inside Codecs.)
final class Codecs {
    // Bit-packing: every value stored in exactly `bits` bits, back to back in a long[] (L48's shifts and masks).
    static int width(long max) { return 64 - Long.numberOfLeadingZeros(max); }      // bits needed for 0..max

    static long[] pack(long[] values, int bits) {
        if (bits == 0) return new long[0];                                          // all zeros: nothing to store
        long[] words = new long[(int) (((long) values.length * bits + 63) / 64)];
        for (int i = 0; i < values.length; i++) {
            long bit = (long) i * bits;
            int w = (int) (bit >>> 6), off = (int) (bit & 63);
            words[w] |= values[i] << off;
            if (off + bits > 64) words[w + 1] |= values[i] >>> (64 - off);           // straddles two words
        }
        return words;
    }

    static long get(long[] words, int bits, int i) {
        if (bits == 0) return 0;
        long bit = (long) i * bits;
        int w = (int) (bit >>> 6), off = (int) (bit & 63);
        long v = words[w] >>> off;
        if (off + bits > 64) v |= words[w + 1] << (64 - off);
        return bits == 64 ? v : v & ((1L << bits) - 1);
    }

    // Frame of reference: per block, store the minimum once and each value as a small offset from it.
    static final class ForBlocks {
        final int block, size;
        final long[] mins;
        final int[] widths;
        final long[][] packed;

        ForBlocks(long[] values) { this(values, 1024); }

        ForBlocks(long[] values, int block) {
            this.block = block; size = values.length;
            int blocks = (values.length + block - 1) / block;
            mins = new long[blocks]; widths = new int[blocks]; packed = new long[blocks][];
            for (int b = 0; b < blocks; b++) {
                int from = b * block, to = Math.min(values.length, from + block);
                long min = Long.MAX_VALUE, max = Long.MIN_VALUE;
                for (int i = from; i < to; i++) { min = Math.min(min, values[i]); max = Math.max(max, values[i]); }
                mins[b] = min; widths[b] = width(max - min);
                long[] offsets = new long[to - from];
                for (int i = from; i < to; i++) offsets[i - from] = values[i] - min;
                packed[b] = pack(offsets, widths[b]);
            }
        }

        long bytes() {                                                              // min (8) + width (1) + words
            long words = 0;
            for (long[] p : packed) words += p.length * 8L;
            return mins.length * 9L + words;
        }

        long sum() {
            long s = 0;
            for (int b = 0; b < mins.length; b++) {
                int n = Math.min(block, size - b * block), bits = widths[b];
                s += mins[b] * n;
                if (bits > 0) for (int i = 0; i < n; i++) s += get(packed[b], bits, i);
            }
            return s;
        }
    }

    // Run-length encoding: (value, how many times in a row). This counts the runs.
    static int runs(int[] values) {
        if (values.length == 0) return 0;
        int r = 1;
        for (int i = 1; i < values.length; i++) if (values[i] != values[i - 1]) r++;
        return r;
    }
}
