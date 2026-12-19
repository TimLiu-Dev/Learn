import java.nio.file.*;
import java.util.List;

public class P1Check {
    public static void main(String[] args) throws Exception {
        for (String file : List.of("bad.mini", "primes.mini")) {
            List<Fun> funs = Parser.parse(Files.readString(Path.of(file)));
            List<String> errors = new Checker(funs).check();
            System.out.println(file + ": " + funs.size() + " functions, " + errors.size() + " error(s)");
            errors.forEach(e -> System.out.println("  " + e));
        }
    }
}
