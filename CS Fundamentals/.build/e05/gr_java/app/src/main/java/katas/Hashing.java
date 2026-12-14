package katas;

import java.nio.charset.StandardCharsets;

final class Hashing {
    private Hashing() { }

    static long hash64(String s) {                            // FNV-1a, then MurmurHash3's fmix64 (L56)
        long h = 0xcbf29ce484222325L;
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) { h ^= b & 0xff; h *= 0x100000001b3L; }
        h ^= h >>> 33; h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L;
        return h ^ (h >>> 33);
    }
}
