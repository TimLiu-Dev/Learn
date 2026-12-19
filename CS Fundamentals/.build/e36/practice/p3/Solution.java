import java.util.*;

public class Practice {
    record Op(String name, int pops, int pushes, Integer jump, boolean falls) {
        Op(String name, int pops, int pushes) { this(name, pops, pushes, null, true); }
    }

    static int maxStack(List<Op> code) {
        Integer[] height = new Integer[code.size()];                // stack height on entry, once known
        Deque<Integer> work = new ArrayDeque<>();
        reach(height, work, 0, 0);
        int max = 0;
        while (!work.isEmpty()) {
            int i = work.removeFirst();
            Op op = code.get(i);
            if (height[i] < op.pops()) throw new IllegalStateException("stack underflow at " + i + " (" + op.name() + ")");
            int after = height[i] - op.pops() + op.pushes();
            max = Math.max(max, after);
            if (op.jump() != null) reach(height, work, op.jump(), after);
            if (op.falls() && i + 1 < code.size()) reach(height, work, i + 1, after);
        }
        return max;
    }

    private static void reach(Integer[] height, Deque<Integer> work, int i, int h) {
        if (height[i] == null) { height[i] = h; work.add(i); }
        else if (height[i] != h) throw new IllegalStateException("inconsistent stack height at " + i + ": " + height[i] + " vs " + h);
    }

    static Op push(String n) { return new Op(n, 0, 1); }
    static final Op IRETURN = new Op("ireturn", 1, 0, null, false);

    static Object attempt(List<Op> code) {
        try { return maxStack(code); } catch (IllegalStateException e) { return "IllegalStateException"; }
    }

    // CHECKS
    public static void main(String[] args) {
        check("straight-line arithmetic", 2, () -> maxStack(List.of(push("bipush 7"), push("iconst_2"), new Op("isub", 2, 1),
                push("iconst_3"), new Op("imul", 2, 1), IRETURN)));
        check("the compare idiom, where both paths reach the join with one value", 2, () -> maxStack(List.of(
                push("iload_0"), push("iload_1"), new Op("if_icmplt", 2, 0, 5, true),
                push("iconst_0"), new Op("goto", 0, 0, 6, false),
                push("iconst_1"),
                IRETURN)));
        check("popping an empty stack is an error", "IllegalStateException",
                () -> attempt(List.of(push("iconst_1"), new Op("iadd", 2, 1), IRETURN)));
        check("two paths with different heights are an error", "IllegalStateException",
                () -> attempt(List.of(push("iload_0"), new Op("ifeq", 1, 0, 4, true), push("iconst_1"), push("iconst_2"), push("iconst_3"), IRETURN)));
        check("unreachable code is ignored", 1,
                () -> maxStack(List.of(push("iconst_1"), IRETURN, push("dead 1"), push("dead 2"), push("dead 3"), new Op("pop3", 3, 0))));
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
