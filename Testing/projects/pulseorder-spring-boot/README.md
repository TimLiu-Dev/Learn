# PulseOrder: a Spring Boot service that needs your tests

Project for [Lesson 0031](../../lessons/0031-project-1a-senior-backend-suite.html). It is used by lessons 0014, 0021 and 0027 to 0030.

**The app is finished and works. You do not write the app. You write the tests.**
Twelve bugs are prepared in `bugs/`. Your tests are good when they pass on the correct app and fail on every bug.

Spring Boot 4.2.1 (Spring Framework 7), Java for the app, Java or Kotlin for the tests, PostgreSQL 18, Flyway, JPA.

## Setup

You need JDK 21 or newer. You do not need Docker: the tests and the local server start a real PostgreSQL as a normal process
(the first run downloads it). Run everything inside this folder.

```bash
./gradlew test          # all tests except the Docker ones
./gradlew test --tests '*OrderPricingTest'    # one class
./gradlew pitest        # mutation testing of the domain package. Fails below 88%, so it fails until you write tests
./gradlew dockerTest    # the Testcontainers example. Needs Docker: it fails when Docker is not running
./gradlew dev           # starts the API on http://localhost:8080, stop it with Ctrl+C
```

Test report: `build/reports/tests/test/index.html`. Mutation report: `build/reports/pitest/index.html`.

## The local server (`./gradlew dev`)

For your own machine only. Its code is in `src/dev`, which is never packaged. It has a new, empty database at each start.

| User | Password | Role |
|---|---|---|
| ana | ana-pass | CUSTOMER |
| bo | bo-pass | CUSTOMER |
| admin | admin-pass | ADMIN |

Tokens are printed at the start. You can also ask for one:

```bash
TOKEN=$(curl -s localhost:8080/dev/login -H 'Content-Type: application/json' \
  -d '{"username":"ana","password":"ana-pass"}' | sed 's/.*:"//; s/".*//')

curl -i localhost:8080/api/orders -H "Authorization: Bearer $TOKEN" -H 'Idempotency-Key: my-first-order' \
  -H 'Content-Type: application/json' -d '{"items":[{"sku":"TEA-1","quantity":2}],"promoCode":null}'
```

- Admin page: <http://localhost:8080/admin/index.html>
- Database: `jdbc:postgresql://localhost:56418/postgres`, user `postgres`, any password. Look inside while the server runs, for example
  with the Database window of IntelliJ IDEA Ultimate, with [DBeaver](https://dbeaver.io/) or with `psql -h localhost -p 56418 -U postgres`.
- Products: `TEA-1`, `COFFEE-1`, `HONEY-1`, and `MUG-1`, which is always sold out.
- The demo payment provider declines everything above 1000.00.
- The PulseCart Android app in "live" mode reaches this server from the emulator at `http://10.0.2.2:8080/`.

## What the app promises

This is the specification. Test against this list, not against the code.

| Request | Answer |
|---|---|
| `GET /api/catalog` (no token needed) | 200 `[{"sku","name","priceCents"}]` |
| `POST /api/orders` with token and `Idempotency-Key` | 201 `{"id","status","totalCents"}` |
| the same customer sends the same key again | the same order again; stock and money are taken once |
| invalid body (`quantity` 1 to 99, 1 to 50 items, unknown sku or promo code) | 400 with `errors`: field name and message |
| no `Idempotency-Key` | 400 |
| no token, or an expired or forged one | 401 |
| the payment is declined | 402, no order, stock unchanged |
| not enough stock, or too many buyers at the same moment | 409 |
| the payment provider is broken | 503, no order, stock unchanged |
| `GET /api/orders/{id}` | 200, or 404 if it does not exist **or belongs to someone else** |
| `GET /api/admin/orders` | newest 100 orders for ADMIN, 403 for customers |
| `POST /api/admin/orders/{id}/cancel` | ADMIN only; the stock comes back once; a second cancel is 409 |

Errors are `application/problem+json`. Prices are whole cents. Promo codes: `SAVE10` is 10% off from 20.00 (the discount is rounded
down), `FIVEOFF` is 5.00 off from 30.00. An idempotency key is a text the client invents for one order, so that a retry after a lost
answer does not order twice.

Known limits, on purpose: cancelling does not refund the payment, and the same key with a *different* body returns the first order.
When very many people buy one product in the same moment, some get 409 "try again" although stock is left. That is the price of
optimistic locking with 10 attempts.

## Layout

```text
src/main/java/com/pulseorder/
  domain/      price rules, no Spring
  orders/      products, orders, stock (JPA, optimistic locking with @Version)
  payment/     PaymentClient, calls the payment provider with RestClient
  web/         controllers, security, error answers
src/main/resources/db/migration/   the Flyway script that creates the tables
src/dev/       the local server: demo users, demo payments. Never packaged
src/test/java, src/test/kotlin     one worked example per layer. YOUR TESTS GO HERE
src/test/java/.../support/         LocalPostgres (a database for tests), Race (many threads at once)
bugs/          the seeded bugs. Do not read them before you hunted
solution/      model tests. Do not read them before you tried
```

## Your tests, layer by layer

Read the worked example of a layer, run it, break it once on purpose, then write the next tests. Work from top to bottom.

**1. Domain** — example `domain/OrderPricingTest.java`, `domain/PromoCodeTest.kt` (lessons 0001 to 0005)
- [ ] an order with each promo code
- [ ] the amounts just below, at and just above each spending limit
- [ ] a discount that has to be rounded
- [ ] promo code null, blank, lower case, with spaces
- [ ] `./gradlew pitest` reaches 88% or more

**2. Web slice** — examples `web/OrderControllerTest.java` (Mockito), `web/AdminControllerTest.kt` (MockK) (lessons 0027, 0021)
- [ ] invalid bodies: 400, and the answer names the field
- [ ] no `Idempotency-Key`: 400
- [ ] no token: 401. A customer on the admin addresses: 403
- [ ] each error of the service has the right status: 402, 404, 409, 503

**3. Persistence** — example `orders/OrderRepositoryTest.java` (lesson 0028)
- [ ] two customers can use the same idempotency key
- [ ] the database refuses the same key twice for one customer, and negative stock
- [ ] optional, with Docker: read and run `orders/PostgresContainerTest.java`

**4. Outgoing HTTP** — example `payment/PaymentClientTest.java` (lesson 0029)
- [ ] the request contains the amount and the `Idempotency-Key` header
- [ ] 402 is "declined"; 429, 500 and a lost connection are "unavailable"

**5. Whole application and races** — outline `orders/OrderRaceTest.java` (lessons 0030, 0021)
- [ ] finish `neverSellsMoreThanTheStock`
- [ ] the same key 10 times at once gives one order
- [ ] a declined payment leaves no order and no missing stock
- [ ] bo cannot read the order of ana
- [ ] cancelling returns the stock, but only once
- [ ] the admin list needs the same number of SQL statements for 1 order and for 5 (Hibernate `Statistics`, lesson 0028)

**Optional extensions**
- [ ] ArchUnit (already in the build): `domain` must not use Spring
- [ ] Contract test with Pact against the Android app (lesson 0014), see below
- [ ] Kafka: publish an `OrderPlaced` event and test it with Awaitility (lesson 0029). Not in this app, so that it runs without Docker

## Contract test with Pact (lesson 0014)

The Android app writes down which requests it sends and which answers it needs: the **contract**. Here the server checks itself
against it. You need the project [`../pulsecart-android`](../pulsecart-android/README.md#contract-test-with-pact-lesson-0014) next to
this one. You do not need Docker, a running server or an emulator.

**1. Run both sides.** The app first, because it writes the contract:

```bash
cd ../pulsecart-android
./gradlew :app:testDebugUnitTest --tests '*PactTest*'
cd ../pulseorder-spring-boot
./gradlew pactTest
```

Expected:

```text
PulseOrderPactTest > theAnswerFitsTheContract(PactVerificationContext) > PulseCartAndroid - a request for the catalog PASSED
```

If you see `Task :pactTest SKIPPED` and `there is no contract file yet`, the app side did not run or did not pass. `./gradlew test` and
the bug hunt leave this test out, because it needs the other project. Read the example: `src/test/java/.../contract/PulseOrderPactTest.java`.

**2. Add a second request.** An order for a product that is sold out.
- [ ] First the Android side: see the tasks in [its README](../pulsecart-android/README.md#contract-test-with-pact-lesson-0014).
- [ ] Run `pactTest` here. It fails: `Did not find a test class method annotated with @State("MUG-1 is sold out")`.
- [ ] Add that `@State` method. It tells the `orders` mock what to do: `when(orders.place(...)).thenThrow(...)`. Now both requests pass.

A *provider state* is this sentence. The app only says which situation it needs. The server decides how to create it.

**3. Break the server on purpose.**
- [ ] In `web/CatalogController.java`, rename `long priceCents` in the record `CatalogItem` to `long price`. The code still compiles.
- [ ] Run `./gradlew pactTest`. It must fail with `Actual map is missing the following keys: priceCents`. The app in the shop would have
  failed in the same way.
- [ ] Run `./gradlew test`. The given tests are still green. Do your own tests notice it?
- [ ] Undo the change. Now *add* a field instead, and run `pactTest` again. It passes: a new field does not hurt an old app. Undo this too.

A contract checks the names and types of the fields, not the values. A wrong price that is still a whole number passes.
At work the two sides share contracts through a **Pact Broker**, a small server that stores them and knows which versions fit together.

Model answer: `solution/java/.../contract/PulseOrderPactSolutionTest.java`. To run it, add `-Psolution` to both commands of step 1.

## Bug hunt

```bash
./bug-hunt.sh              # your tests against all 12 bugs, about 2 to 3 minutes
./bug-hunt.sh 03 07        # only these
./bug-hunt.sh --solution   # with the model tests
./gradlew test -Pbug=03    # one bug, with the full output
```

It prints `CAUGHT` or `MISSED` with a hint. The given examples alone catch 0 of 12.
A `CAUGHT` only counts if the test fails for the right reason: read the failure message.

## Done checklist

- [ ] `./gradlew test` is green, without `@Disabled` tests of your own
- [ ] `./bug-hunt.sh` says 12 of 12
- [ ] `./gradlew pitest` is green
- [ ] No `Thread.sleep` and no `@DirtiesContext` in your tests
- [ ] You ran the race tests 10 times and they were green 10 times
- [ ] You compared your tests with `solution/` and wrote down two differences
- [ ] You can explain for each layer which bug it finds that the other layers do not

## What your CV may say

Only what you did yourself, and only after the checklist. For example:

> Wrote the automated test suite for a Spring Boot 4 practice service (JUnit, MockMvc slices with JWT roles, real PostgreSQL with
> Flyway, RestClient tests, concurrency tests). It detects all 12 seeded defects; PIT mutation score of the domain package: __%.

Call it a practice project and say that the service was given. Do not claim production experience, users, or saved time and money.
