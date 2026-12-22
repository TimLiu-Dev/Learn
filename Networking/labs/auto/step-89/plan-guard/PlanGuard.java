// PlanGuard.java · run: java PlanGuard.java <plan.tsv> <protected-type>[,<type>...]
// Feeds a real Terraform/OpenTofu plan into YOUR Step 89 lab solution.
// Put your passing lab code in Solution.java next to this file (Java 22+ compiles both).
// Make plan.tsv with:
//   tofu show -json tfplan | jq -r '.resource_changes[] | [.type, .name, (.change.actions | join(","))] | @tsv' > plan.tsv
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

public class PlanGuard {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("usage: java PlanGuard.java plan.tsv type1[,type2...]");
            System.exit(2);
        }
        List<Solution.PlanChange> plan = Files.readAllLines(Path.of(args[0])).stream()
                .filter(line -> !line.isBlank())
                .map(Solution.PlanChange::fromTsv)
                .toList();
        plan.forEach(c -> System.out.printf("  %-30s %s%n", c.type() + "." + c.name(), c.actions()));
        String verdict = Solution.evaluatePullRequest(Set.of(args[1].split(",")), plan, List.of(), List.of());
        System.out.println("VERDICT: " + verdict);
        System.exit(verdict.equals("APPROVE") ? 0 : 1);      // non-zero fails the CI job
    }
}
