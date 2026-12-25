# ShopPulse E2E: tests across the whole system

Capstone project for [Lesson 0026](../../lessons/0026-project-2-sdet-e2e-capstone.html). It is used by lessons 0017, 0018, 0020 and 0024.

The two apps are given: [PulseOrder](../pulseorder-spring-boot/README.md) (Spring Boot API and admin page) and
[PulseCart](../pulsecart-android/README.md) (Android). **You write the end-to-end tests, the load test goals and the CI pipeline.**

End-to-end tests are slow and find few details. Keep only a handful for the paths that must never break, and test the details
in the two app projects.

## Setup

You need Node 22 or newer, JDK 21 or newer, and Google Chrome. Docker is not needed.
The folder `pulseorder-spring-boot` must be next to this one.

```bash
npm ci
npx playwright test           # starts PulseOrder by itself, runs the tests, stops it again
npx playwright test --ui      # the same with a window: best for learning
npm run smoke                 # only the tests with the tag @smoke
npm run typecheck             # Playwright does not check types by itself
npx playwright show-report    # the last HTML report
```

If a PulseOrder server already runs on port 8080, Playwright uses that one. Another address: `BASE_URL=http://... npx playwright test`.
Never point these tests at a system that you do not own.

| Tool | Needed for | Install |
|---|---|---|
| [k6](https://grafana.com/docs/k6/latest/set-up/install-k6/) | load test | `brew install k6` |
| [Maestro](https://docs.maestro.dev/) | Android flow, also needs an emulator | see its documentation |

## Layout

```text
playwright.config.ts     projects "setup", "api" and "admin", starts the server
tests/api/               API tests, no browser
tests/admin/             login.setup.ts signs in once and saves the session (storageState); the other tests reuse it
pages/AdminPage.ts       page object
support/                 demo users, small API client
solution/                model tests: SOLUTION=1 npx playwright test. Look only after your own try
perf-k6/                 k6 load test
maestro/                 Android smoke flow
.github/workflows/ci.yml the pipeline
```

## Your tests

The open tests are already in the files as `test.fixme(...)`. They show up as skipped until you write them.

**API** (`tests/api/orders.spec.ts`, lessons 0018 and 0021)
- [x] catalog, place and read an order, same key twice (given)
- [ ] bo cannot read the order of ana
- [ ] no token: 401. Customer on the admin list: 403
- [ ] quantity 0: 400. Sold out: 409. Payment declined: 402
- [ ] a promo code lowers the total

**Admin page** (`tests/admin/orders.spec.ts`, lesson 0018)
- [x] cancel an order (given)
- [ ] a customer is refused, a wrong password shows a message
- [ ] signing out hides the orders, also after a reload
- [ ] the page shows a message when the server answers 500 (`page.route`)

**Accessibility** (`tests/admin/accessibility.spec.ts`, lesson 0019)
- [x] axe-core check of the orders page (given)
- [ ] axe-core check of the sign-in form
- [ ] cancel an order with the keyboard only

**Load** (`perf-k6/checkout-load.js`, lesson 0020)
```bash
(cd ../pulseorder-spring-boot && ./gradlew dev)       # terminal 1
k6 run -e DURATION=10s perf-k6/checkout-load.js       # terminal 2, a short try
```
- [ ] run it, write down p95 and p99, and choose limits you can defend
- [ ] make it fail on purpose: raise `rate` (10, 200, 1000) until a threshold breaks. What breaks first, and why?

**Android** (`maestro/checkout_smoke.yaml`, lesson 0017)
```bash
(cd ../pulsecart-android && ./gradlew :app:installDebug)    # with a running emulator
maestro test maestro/checkout_smoke.yaml
```
- [ ] a second flow: the travel mug (`MUG-1`) is sold out, and the app says so

**CI** (`.github/workflows/ci.yml`, lesson 0024)

| When | What |
|---|---|
| pull request and push to main | Android local tests, backend tests with mutation score, Playwright `@smoke` |
| push to main only | Testcontainers test, all Playwright tests on 2 machines, one merged report |
| every night, or by hand | k6 load test |

GitHub only runs workflows from the root of a repository. Make your own repository with the three project folders side by side
and copy the file to `.github/workflows/ci.yml` there. The `backend` job stays red until your domain tests reach the mutation score.
- [ ] the pipeline is green in your repository
- [ ] a pull request with a deliberate mistake is stopped by it
- [ ] optional: a nightly job with an Android emulator and the Maestro flow

**From the other projects:** the Pact contract (0014) and the API, Selenium and Appium tests in [`../shop-tests-kotlin`](../shop-tests-kotlin/README.md) are part of the
capstone too. Add at least the contract and the API tests to the pipeline. AI evaluation (0022) is optional.

## Bug hunt

The seeded bugs of PulseOrder also work here:

```bash
BUG=05 npx playwright test       # starts the server with bug 05
```

Port 8080 must be free. Try 02, 03, 04, 05 and 11. Your tests should catch the first four. Bug 11 (cancel twice returns the stock twice) is hard to see here,
because the page hides the button after the first cancel. That is a good example of a bug that belongs to a lower test layer.

## Done checklist

- [ ] `npx playwright test` is green and has no `fixme` left
- [ ] `npx playwright test --repeat-each=5` is green too: no flaky tests
- [ ] No `waitForTimeout` in your code, and only role, label or text locators
- [ ] Bugs 02 to 05 are caught
- [ ] You ran k6 and the Maestro flow on your machine
- [ ] The pipeline ran on GitHub, and you can explain every job
- [ ] You can say which of these tests you would delete first, and why

## What your CV may say

Only what you did yourself, and only after the checklist. For example:

> Built end-to-end tests for a practice shop system: Playwright (TypeScript) for API and admin page with axe-core checks, a k6 load
> test with thresholds, a Maestro smoke flow for the Android app, and a GitHub Actions pipeline with sharding and merged reports.

Say that the apps were given. Do not claim production traffic, numbers of users, or time saved.

## What was checked when this project was written (2026-12-23, macOS)

- Run: Playwright (given and model tests, sharding, merged report), type check, actionlint on the workflow, bugs 02, 04, 05 and 11.
- Run on 2026-12-24: the k6 test (full length, and with a rate of 1000 until a threshold broke), the Maestro flow on an Android 14 emulator,
  and the Testcontainers test with Docker.
- **Not run:** the workflow on GitHub itself. If something does not work there, fixing it is real CI work.
