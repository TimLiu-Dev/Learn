package libsys.domain;

/** A business rule said no. The message is the reason the batch reports, e.g. "item on loan B0001". */
public final class Rejection extends RuntimeException {
    public Rejection(String reason) {
        super(reason, null, false, false); // no stack trace: this is an outcome, not a crash
    }
}
