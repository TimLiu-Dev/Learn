import java.util.List;

// A classic 5-stage in-order pipeline (IF ID EX MEM WB), one instruction per cycle, timed by rules.
public class Pipeline {
    record Instr(String text, String dest, List<String> srcs, boolean load, boolean taken) {
        Instr(String text, String dest, List<String> srcs) { this(text, dest, srcs, false, false); }
    }

    static int[][] schedule(List<Instr> prog, boolean forwarding) {   // per instruction: IF, ID, EX cycles
        int n = prog.size();
        int[] fetch = new int[n], id = new int[n], ex = new int[n];
        for (int i = 0; i < n; i++) {
            int redirect = i > 0 && prog.get(i - 1).taken() ? ex[i - 1] + 1 : 0;   // taken branch resolves in EX
            fetch[i] = Math.max(i == 0 ? 1 : id[i - 1], redirect);              // IF waits while ID is busy
            id[i] = Math.max(fetch[i] + 1, i == 0 ? 0 : ex[i - 1]);             // ID waits while EX is busy
            int e = id[i] + 1;
            for (String s : prog.get(i).srcs()) {
                int p = i - 1;
                while (p >= 0 && !s.equals(prog.get(p).dest())) p--;            // latest writer of s
                if (p < 0) continue;
                if (!forwarding) e = Math.max(e, ex[p] + 3);                    // read the register file after WB
                else if (prog.get(p).load()) e = Math.max(e, ex[p] + 2);        // loaded value exists after MEM
                else e = Math.max(e, ex[p] + 1);                                // ALU result forwarded from EX
            }
            ex[i] = e;
        }
        int[][] t = new int[n][];
        for (int i = 0; i < n; i++) t[i] = new int[] {fetch[i], id[i], ex[i]};
        return t;
    }

    static void show(List<Instr> prog, boolean forwarding) {
        int[][] t = schedule(prog, forwarding);
        int last = t[t.length - 1][2] + 2;
        System.out.println(forwarding ? "with forwarding:" : "without forwarding:");
        StringBuilder head = new StringBuilder(String.format("%-18s", ""));
        for (int c = 1; c <= last; c++) head.append(String.format("%4d", c));
        System.out.println(head);
        for (int i = 0; i < prog.size(); i++) {
            int f = t[i][0], d = t[i][1], e = t[i][2];
            StringBuilder row = new StringBuilder(String.format("%-18s", prog.get(i).text()));
            for (int c = 1; c <= last; c++) {
                String cell = c == f ? "IF" : c > f && c < d ? "s" : c == d ? "ID" : c > d && c < e ? "s"
                    : c == e ? "EX" : c == e + 1 ? "MEM" : c == e + 2 ? "WB" : "";
                row.append(String.format("%4s", cell));
            }
            System.out.println(row);
        }
        System.out.println(prog.size() + " instructions in " + last + " cycles\n");
    }

    public static void main(String[] args) {
        List<Instr> prog = List.of(
            new Instr("lw  x1, 0(x10)", "x1", List.of("x10"), true, false),
            new Instr("add x2, x1, x1", "x2", List.of("x1")),                 // load-use
            new Instr("sub x3, x2, x4", "x3", List.of("x2", "x4")),           // ALU to ALU
            new Instr("beq x3, x0, L", null, List.of("x3"), false, true),     // taken: 2 wrong fetches flushed
            new Instr("L: or x5, x3, x6", "x5", List.of("x3", "x6")));
        show(prog, false);
        show(prog, true);
    }
}
