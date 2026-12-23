package payvault;

/** Exercise 1 - Lesson 24: an invalid command cannot exist. Throw IllegalArgumentException. */
public record TransferCommand(String from, String to, long cents) {
    public TransferCommand {
        // TODO: reject blank accounts, a transfer to the same account, and amounts of zero or less
    }
}
