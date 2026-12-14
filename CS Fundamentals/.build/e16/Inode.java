import java.util.List;

// Where does byte N of a file live? 12 direct pointers, then single, double and triple indirect blocks.
public class Inode {
    static final long BLOCK = 4096, PTRS = BLOCK / 4, DIRECT = 12;   // 4-byte addresses: 1024 per block

    record Location(String path, int reads) {}

    // The pointer path to the block holding this byte, and the disk reads needed (inode already in memory).
    static Location locate(long offset) {
        long n = offset / BLOCK;                                   // file block number
        if (n < DIRECT) return new Location("direct[" + n + "]", 1);
        n -= DIRECT;
        if (n < PTRS) return new Location("single[" + n + "]", 2);
        n -= PTRS;
        if (n < PTRS * PTRS) return new Location("double[" + n / PTRS + "][" + n % PTRS + "]", 3);
        n -= PTRS * PTRS;
        return new Location("triple[" + n / (PTRS * PTRS) + "][" + n / PTRS % PTRS + "][" + n % PTRS + "]", 4);
    }

    public static void main(String[] args) {
        for (long offset : List.of(0L, 40_000L, 100_000L, 5_000_000L, 1_000_000_000L, 100_000_000_000L)) {
            Location at = locate(offset);
            System.out.printf("byte %,15d -> %-20s disk reads: %d%n", offset, at.path(), at.reads());
        }
        long blocks = 0;
        String[] names = {"direct", "+ single", "+ double", "+ triple"};
        long[] adds = {DIRECT, PTRS, PTRS * PTRS, PTRS * PTRS * PTRS};
        for (int i = 0; i < names.length; i++) {
            blocks += adds[i];
            System.out.printf("%-9s max file %,21d bytes%n", names[i], blocks * BLOCK);
        }
    }
}
