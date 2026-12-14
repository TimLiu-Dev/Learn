// Client -> A -> B -> C, in virtual time. Each service does some work, then calls the next one.
// Per-hop timeouts: every caller waits up to 1000 ms from the moment it calls.
// Propagated deadline: every hop passes on what's left of the client's 1000 ms, as gRPC's grpc-timeout header does.
public class Deadlines {
    static final String[] NAME = {"A", "B", "C"};
    static final int[] WORK = {200, 300, 800};           // ms of work in each service
    static final int TIMEOUT = 1000;
    static int lastBusy;                                 // when the last service stopped working

    record Reply(String status, int at) {}

    static Reply serve(int i, int start, int deadline, boolean propagate) {
        int end = start + WORK[i];
        if (propagate && end > deadline) {               // the server checks its deadline and stops
            lastBusy = Math.max(lastBusy, deadline);
            System.out.printf("  %s: started at %4d, deadline hit at %4d -> DEADLINE_EXCEEDED, stops work%n", NAME[i], start, deadline);
            return new Reply("DEADLINE_EXCEEDED", deadline);
        }
        lastBusy = Math.max(lastBusy, end);
        if (i == NAME.length - 1) {
            System.out.printf("  %s: worked %4d-%4d -> OK%n", NAME[i], start, end);
            return new Reply("OK", end);
        }
        int downstreamDeadline = propagate ? deadline : end + TIMEOUT;
        System.out.printf("  %s: worked %4d-%4d, calls %s with grpc-timeout: %dm%n", NAME[i], start, end, NAME[i + 1], downstreamDeadline - end);
        Reply r = serve(i + 1, end, downstreamDeadline, propagate);
        if (r.at() > downstreamDeadline) {
            System.out.printf("  %s: gave up on %s at %4d -> DEADLINE_EXCEEDED%n", NAME[i], NAME[i + 1], downstreamDeadline);
            return new Reply("DEADLINE_EXCEEDED", downstreamDeadline);
        }
        System.out.printf("  %s: got %s from %s at %4d, replies%n", NAME[i], r.status(), NAME[i + 1], r.at());
        return r;
    }

    static void run(boolean propagate) {
        System.out.println(propagate ? "Propagated deadline:" : "Per-hop timeouts:");
        lastBusy = 0;
        Reply r = serve(0, 0, TIMEOUT, propagate);
        String client = r.at() <= TIMEOUT ? r.status() + " at " + r.at() : "DEADLINE_EXCEEDED at " + TIMEOUT + " (gave up)";
        System.out.printf("  client: %s; servers busy until %d, %d ms after the client stopped waiting%n",
                client, lastBusy, Math.max(0, lastBusy - TIMEOUT));
    }

    public static void main(String[] args) {
        run(false);
        run(true);
    }
}
