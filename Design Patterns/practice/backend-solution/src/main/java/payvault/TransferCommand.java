package payvault;

/** Exercise 1 - Lesson 24: an invalid command cannot exist. Throw IllegalArgumentException. */
public record TransferCommand(String from, String to, long cents) {
    public TransferCommand {
        if (from == null || from.isBlank() || to == null || to.isBlank())
            throw new IllegalArgumentException("Both accounts are required");
        if (from.equals(to)) throw new IllegalArgumentException("Accounts must differ");
        if (cents <= 0) throw new IllegalArgumentException("Amount must be positive");
    }
}
