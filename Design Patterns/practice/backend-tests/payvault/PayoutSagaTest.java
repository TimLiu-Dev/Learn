package payvault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.*;
import org.junit.jupiter.api.Test;
import payvault.PayoutSaga.*;

class PayoutSagaTest {
    private final List<String> log = new ArrayList<>();
    private RuntimeException bankError;
    private Optional<Boolean> bankAnswer = Optional.empty();

    private final PayoutSaga saga = new PayoutSaga(
            new Holds() {
                public void reserve(String id, long cents) { log.add("reserve"); }
                public void release(String id) { log.add("release"); }
                public void capture(String id) { log.add("capture"); }
            },
            new Bank() {
                public void payOut(String id, long cents) { if (bankError != null) throw bankError; }
                public Optional<Boolean> wasPaid(String id) { return bankAnswer; }
            });

    @Test void settles() {
        assertEquals(Status.SETTLED, saga.run("p", 5));
        assertEquals(List.of("reserve", "capture"), log);
    }
    @Test void compensatesAfterARejection() {
        bankError = new PayoutRejected();
        assertEquals(Status.COMPENSATED, saga.run("p", 5));
        assertEquals(List.of("reserve", "release"), log);
    }
    @Test void keepsTheHoldAfterATimeout() {
        bankError = new PayoutTimeout();
        assertEquals(Status.UNKNOWN, saga.run("p", 5));
        assertEquals(List.of("reserve"), log);
    }
    @Test void reconcilesOnceTheBankKnows() {
        assertEquals(Status.UNKNOWN, saga.reconcile("p"));
        bankAnswer = Optional.of(true);
        assertEquals(Status.SETTLED, saga.reconcile("p"));
        bankAnswer = Optional.of(false);
        assertEquals(Status.COMPENSATED, saga.reconcile("p"));
        assertEquals(List.of("capture", "release"), log);
    }
}
