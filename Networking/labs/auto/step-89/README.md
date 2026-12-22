# Step 89 · Terraform/OpenTofu tests and a plan guard

Lesson: `lessons/0085-terraform-and-gitops-networking.html`.
Status: written from the docs (developer.hashicorp.com/terraform/language/tests and /mocking,
/internals/json-format, opentofu.org docs) in 2026-12. **Not yet run.** Tell your teacher if
anything differs.

This step runs **on your Mac** (no Linux kernel needed) and doesn't use the `auto` topology.

| Folder | What |
|---|---|
| `vpc-module/` | a VPC module and `tests/vpc.tftest.hcl`: unit tests against a mocked `aws` provider |
| `plan-guard/` | `terraform_data` demo, `plan2tsv.sh` (JSON plan → TSV) and `PlanGuard.java`, which runs your Step 89 Java lab solution on a real plan |

```sh
brew install opentofu jq                   # or: brew tap hashicorp/tap && brew install hashicorp/tap/terraform
cd labs/auto/step-89/vpc-module && tofu init && tofu test   # from the course root, on the Mac
cd ../plan-guard && tofu init && tofu apply -auto-approve
```

`PlanGuard.java` needs your lab solution saved next to it as `Solution.java`
(Java 22+ compiles both files when you run `java PlanGuard.java ...`).
