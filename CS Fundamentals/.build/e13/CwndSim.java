public class CwndSim {
    // Reno's congestion window, one line per round trip, counted in segments (RFC 5681).
    public static void main(String[] args) {
        int capacity = 24;       // the path holds 24 segments; one more and a router queue drops something
        int timeoutAt = 21;      // a burst of loss at this round kills the ACK clock entirely
        int cwnd = 1, ssthresh = 64;
        for (int rtt = 1; rtt <= 30; rtt++) {
            String phase = cwnd < ssthresh ? "slow start" : "avoidance ";
            String event;
            if (rtt == timeoutAt) {                    // no ACKs come back: wait for the retransmission timer
                ssthresh = Math.max(cwnd / 2, 2);
                event = "TIMEOUT  -> ssthresh " + ssthresh + ", cwnd 1";
                print(rtt, cwnd, phase, event);
                cwnd = 1;
            } else if (cwnd > capacity) {              // a drop, noticed through 3 duplicate ACKs
                ssthresh = Math.max(cwnd / 2, 2);
                event = "3 dup ACKs -> halve to " + ssthresh;
                print(rtt, cwnd, phase, event);
                cwnd = ssthresh;                       // fast recovery: carry on from half, not from 1
            } else {
                print(rtt, cwnd, phase, "");
                cwnd = cwnd < ssthresh ? Math.min(cwnd * 2, Math.max(ssthresh, 2)) : cwnd + 1;
            }
        }
    }

    static void print(int rtt, int cwnd, String phase, String event) {
        System.out.println(String.format("rtt %2d  cwnd %2d  %s %-33s %s", rtt, cwnd, phase, "#".repeat(cwnd), event).stripTrailing());
    }
}
