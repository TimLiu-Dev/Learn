package payvault;

import java.util.Optional;

/**
 * Exercise 6 - Lesson 30: hold the money, pay out, and compensate ONLY after a definite rejection.
 * After a timeout nobody knows what happened: return UNKNOWN, keep the hold, and let reconcile() ask the bank.
 */
public class PayoutSaga {
    public enum Status { SETTLED, COMPENSATED, UNKNOWN }
    public static class PayoutRejected extends RuntimeException {}
    public static class PayoutTimeout extends RuntimeException {}

    public interface Holds { void reserve(String payoutId, long cents); void release(String payoutId); void capture(String payoutId); }
    public interface Bank {
        void payOut(String payoutId, long cents);     // payoutId is also the idempotency key
        Optional<Boolean> wasPaid(String payoutId);   // empty: the bank does not know yet
    }

    private final Holds holds;
    private final Bank bank;

    public PayoutSaga(Holds holds, Bank bank) { this.holds = holds; this.bank = bank; }

    public Status run(String payoutId, long cents) {
        holds.reserve(payoutId, cents);
        try {
            bank.payOut(payoutId, cents);
        } catch (PayoutRejected e) {
            holds.release(payoutId);
            return Status.COMPENSATED;
        } catch (PayoutTimeout e) {
            return Status.UNKNOWN;
        }
        holds.capture(payoutId);
        return Status.SETTLED;
    }

    public Status reconcile(String payoutId) {
        var paid = bank.wasPaid(payoutId);
        if (paid.isEmpty()) return Status.UNKNOWN;
        if (paid.get()) {
            holds.capture(payoutId);
            return Status.SETTLED;
        }
        holds.release(payoutId);
        return Status.COMPENSATED;
    }
}
