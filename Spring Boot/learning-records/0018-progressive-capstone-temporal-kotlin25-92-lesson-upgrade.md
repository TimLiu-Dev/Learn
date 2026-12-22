# Learning Record 0018: Progressive Section-by-Section Capstone, Temporal, Kotlin 2.5 & 92-Lesson 80/20 Rebalance

**Date:** 2026-12-21  
**Status:** active

## Context & Learner Decisions
Before beginning study from Lesson `0001`, the learner requested a complete end-to-end audit of the master plan, all lessons, interactive labs, 2027 tech currency, and study workflow, confirming four design choices:
1. **Preserve Phase 0 Zero-Backend Entry Foundations (`0001`–`0003`):** Keep zero-backend onboarding crystal clear while adding Tomcat 11 NIO / Virtual-Thread dispatch and HTTP/2 + HTTP/3 architectural clarity.
2. **80/20 Backend Rebalance & Temporal Addition (`0001`–`0092`, 78 Core + 14 Optional):** Added **Lesson `0054` (Durable Execution with Temporal vs. AWS Step Functions)** right after Sagas (`0053`), and promoted **AWS VPC & Zero-Trust IAM/OIDC (`0075`)** plus **AWS SQS+DLQ & ECS Fargate (`0076`)** into Core Stage 3 (`Phase 17`), keeping deep K8s CFS/HPA (`0079`), Helm/Cosign (`0080`), and Terraform authoring (`0081`) on the Stage 4 Optional Shelf.
3. **One Growing Polyglot Capstone Across Every Section (`nexus-commerce` `v0.1` → `v3.0`):** Created `reference/nexus-commerce-progressive-plan.html`, embedded checkable per-phase project deliverable cards in all 21 phases of `index.html`, and added a tailored **`nexus-commerce` Progressive Project Step** callout inside every single lesson (`0001`–`0092`), splitting `core-api` in **Java 25 LTS** and `fulfillment-worker` in **Kotlin 2.5**.
4. **Hands-On Self-Bootstrapping:** Left creating `nexus-commerce/` on disk to the learner during Phase 0/1, paired with a **3-Loop Senior Study Workflow** at the top of `index.html`.

## Technical & Bug Remediations Applied
- **2027 Version Currency:** Standardized Kotlin to **Kotlin 2.5** (released Dec 2, 2026; teaching stable Context Parameters & `kotlin.uuid.Uuid` in `0058` while noting Spring Boot 4.2's `2.2+` minimum baseline), upgraded `0026` to **JUnit 6 + Jackson 3 `JsonMapper` + `Clock.fixed`**, upgraded Docker/CI/Buildpack lessons (`0060`, `0069`, `0070`, `0071`) to **Java 25 LTS** (removing JDK-24-deleted `-XX:+ZGenerational` flags and adding GitHub OIDC + CycloneDX SBOM + `oasdiff`), and updated `0027` to `postgres:19-alpine` + Valkey 9 / Redis 7–8 validator support.
- **UI, CSS, Cross-Reference & Depth Fixes:** Fixed undefined `.card` and `.callout.warn` CSS styles, made `.solution-drawer` sync automatically with the active `Java 25` / `Kotlin 2.5` language selection in `assets/app.js`, fixed stale `Lessons 0041–0042` references in `0064` & `index.html`, expanded all 12 thin (`<900`-word) lessons with `<h3>` subsections/tables/diagrams, and upgraded all remaining 2-assertion labs to 3–4 assertions.
