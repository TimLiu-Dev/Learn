package libsys;

/**
 * Riverside Libraries membership and billing batch.
 *
 * Usage: libbatch --today YYYY-MM-DD events.csv
 */
public class Main {
    public static void main(String[] args) {
        int rc = LibrarySystem.getInstance().runBatch(args);
        System.exit(rc);
    }
}
