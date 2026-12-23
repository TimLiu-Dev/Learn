# orders-platform

A small orders API and everything needed to ship and run it: tests, images, blue/green releases, Kubernetes with GitOps and canaries, signed images, and preview environments.

Copy this folder into your own repository, then follow the terminal guides in the course (`projects/capstone-*-runbook.html`). Step 1 of the first guide replaces `YOUR_GITHUB_USER` and `YOUR_GITHUB_LOGIN`. Rewrite this README as you go: it becomes your portfolio page.

| Folder | What it is | Used from |
|---|---|---|
| `app/` | Spring Boot API, database migration, tests, Dockerfile | Capstone 1 |
| `compose/` | Blue/green on one machine, with Caddy, Prometheus and Grafana | Capstone 1 |
| `.github/workflows/` | Test, build and push the image | Capstone 1 |
| `cluster/` | A four-node kind cluster and its platform tools | Capstone 2A |
| `gitops/orders/`, `gitops/argocd/` | What Argo CD deploys | Capstone 2A |
| `load/` | k6 load test | Capstone 2A |
| `terraform/` | One-day AWS lab: VPC, EKS, RDS. Costs money while it exists | Capstone 2A |
| `golden-path/` | Reusable workflow: test, build, scan, sign | Capstone 2B |
| `gitops/policies/`, `gitops/secrets/` | Kyverno rules, and passwords from Vault | Capstone 2B |
| `scripts/dora.py` | Deployment frequency and lead time from Git history | Capstone 2B |
| `docs/` | Templates for decisions and postmortems | All |
