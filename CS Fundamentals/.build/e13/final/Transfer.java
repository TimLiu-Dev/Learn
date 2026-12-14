import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Reliable transfer over a simulated lossy channel, in virtual time (1 tick = 1 ms).
// Stop-and-wait is simply a sliding window of size 1.
public class Transfer {
    static final int DELAY = 10;   // one-way delay, ms
    static final int RTO = 30;     // retransmission timeout, ms (a little above the 21 ms round trip)
    static final int N = 1000;     // packets to deliver

    record Msg(int seq, int arrivesAt) {}   // data: its sequence number; ACK: the next sequence expected

    record Result(int ms, int sent, boolean inOrder) {}

    static Result run(int window, double loss, long seed) {
        Random rnd = new Random(seed);
        ArrayDeque<Msg> toReceiver = new ArrayDeque<>(), toSender = new ArrayDeque<>();
        List<Integer> delivered = new ArrayList<>();
        int base = 0, next = 0, timerStart = 0, sent = 0;   // sender: oldest unacked, next new, timer
        int expected = 0;                                   // receiver: next in-order sequence number
        int now = 0;
        while (base < N) {
            // 1. Receiver: accept only the next in-order packet; always answer with a cumulative ACK.
            while (!toReceiver.isEmpty() && toReceiver.peek().arrivesAt() == now) {
                Msg m = toReceiver.poll();
                if (m.seq() == expected) { delivered.add(m.seq()); expected++; }
                if (rnd.nextDouble() >= loss) toSender.add(new Msg(expected, now + DELAY));  // ACKs get lost too
            }
            // 2. Sender: an ACK for something new slides the window and restarts the timer.
            while (!toSender.isEmpty() && toSender.peek().arrivesAt() == now) {
                int ack = toSender.poll().seq();
                if (ack > base) { base = ack; timerStart = now; }
            }
            // 3. Timeout: go back to the oldest unacknowledged packet and resend from there.
            if (base < next && now - timerStart >= RTO) { next = base; timerStart = now; }
            // 4. Send at most one packet per ms, if the window has room.
            if (next < N && next < base + window) {
                if (next == base) timerStart = now;
                if (rnd.nextDouble() >= loss) toReceiver.add(new Msg(next, now + DELAY));
                next++;
                sent++;
            }
            now++;
        }
        boolean inOrder = delivered.size() == N;
        for (int i = 0; i < delivered.size(); i++) inOrder &= delivered.get(i) == i;
        return new Result(now, sent, inOrder);
    }

    public static void main(String[] args) {
        int[] windows = {1, 8, 32};
        System.out.println("loss   packets/s: W=1 (stop-and-wait)   W=8      W=32    sends per packet (W=32)");
        boolean allOk = true;
        for (double loss : new double[]{0.0, 0.01, 0.05, 0.10, 0.20}) {
            StringBuilder row = new StringBuilder(String.format("%4.0f%%", loss * 100));
            Result last = null;
            for (int w : windows) {
                last = run(w, loss, 42);
                allOk &= last.inOrder();
                row.append(String.format(w == 1 ? "%22.0f" : "%10.0f", N * 1000.0 / last.ms()));
            }
            row.append(String.format("%12.2f", (double) last.sent() / N));
            System.out.println(row);
        }
        System.out.println(allOk ? "every run delivered all 1000 packets once, in order" : "BUG: a run lost or reordered data");
    }
}
