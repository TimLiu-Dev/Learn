import java.nio.file.*;
import java.util.*;

public class P2Ir {
    public static void main(String[] args) throws Exception {
        Ir.IrFun gcd = Ir.lowerAll(Files.readString(Path.of("primes.mini"))).stream().filter(f -> f.name.equals("gcd")).findFirst().orElseThrow();
        System.out.print(gcd);
        Opt.Liveness lv = Opt.liveness(gcd);
        System.out.println("liveness converged after " + lv.rounds() + " rounds:");
        for (Ir.Block b : gcd.blocks)
            System.out.println("  " + String.format("%-6s", b.label) + " -> " + String.format("%-7s", String.join(", ", gcd.succ(b)))
                    + " in " + new TreeSet<>(lv.liveIn().get(b.label)) + "  out " + new TreeSet<>(lv.liveOut().get(b.label)));

        Ir.IrFun scale = Ir.lowerAll(Files.readString(Path.of("scale.mini"))).stream().filter(f -> f.name.equals("scale")).findFirst().orElseThrow();
        System.out.println("\nbefore:");
        System.out.print(scale);
        String stats = Opt.optimise(scale);
        System.out.println("after:");
        System.out.print(scale);
        System.out.println(stats);

        System.out.println("\nprimes.mini:");
        for (Ir.IrFun fn : Ir.lowerAll(Files.readString(Path.of("primes.mini")))) System.out.println("  " + Opt.optimise(fn));
    }
}
