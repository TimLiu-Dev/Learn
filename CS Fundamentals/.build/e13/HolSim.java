import java.util.ArrayList;
import java.util.List;

public class HolSim {
    record Packet(char stream, int seq, int arrivesAt) {}

    public static void main(String[] args) {
        // Three streams, four packets each, sent interleaved one per ms: A1 B1 C1 A2 B2 C2 ...
        // The path takes 10 ms one way. A2 is lost; its retransmission arrives at t = 40 ms.
        List<Packet> wire = new ArrayList<>();                    // in sending order = transport order
        int t = 0;
        for (int seq = 1; seq <= 4; seq++)
            for (char s : new char[]{'A', 'B', 'C'}) {
                boolean lost = s == 'A' && seq == 2;
                wire.add(new Packet(s, seq, lost ? 40 : t + 10));
                t++;
            }
        System.out.println("stream  all its packets arrived  ready over TCP  ready over QUIC");
        for (char s : new char[]{'A', 'B', 'C'}) {
            int last = 0, arrived = 0, tcp = 0;
            for (int i = 0; i < wire.size(); i++)
                if (wire.get(i).stream() == s) { last = i; arrived = Math.max(arrived, wire.get(i).arrivesAt()); }
            // TCP: one ordered byte stream. A byte is handed to the app only when
            // every earlier byte, from ANY stream, has arrived.
            for (int i = 0; i <= last; i++) tcp = Math.max(tcp, wire.get(i).arrivesAt());
            // QUIC: ordering is per stream, so only this stream's own packets matter.
            int quic = arrived;
            System.out.printf("  %c     %8d ms              %5d ms        %5d ms%n", s, arrived, tcp, quic);
        }
    }
}
