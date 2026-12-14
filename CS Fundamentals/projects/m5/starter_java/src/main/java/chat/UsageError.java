package chat;

/** Bad command line or unreadable input file: main prints "error: <message>" and exits with 2. */
public class UsageError extends Exception {
    public UsageError(String message) {
        super(message);
    }
}
