# PulseCart Android (Project 1)

The milestone project of [Lesson 0013](../../lessons/0013-project-1-senior-dev-suite.html).

PulseCart is a small shop app: catalog, cart, checkout, "Order confirmed". **The app is finished and works. Your job is to write its tests.** You get one worked example per layer and a list of tests to write. Then `./bug-hunt.sh` puts 12 bugs into the app, one at a time, and tells you which ones your tests catch.

You do not need to change the app code. Do not open `bugs/` or `solution/` before you have tried: they are the answers.

## Setup

You need:

- **A JDK, version 17 or newer**, to start Gradle (checked with JDK 26). The code is compiled and tested with **JDK 21**. Gradle finds it, or downloads it on the first build.
- **The Android SDK with platform 37.2.** Android Studio offers to install it when you open this folder. Without Android Studio: `sdkmanager "platforms;android-37.2"`.
- **The place of the SDK.** Android Studio writes it to `local.properties`. In a terminal, set `ANDROID_HOME` or write that file yourself with one line: `sdk.dir=/path/to/Android/sdk`. Git ignores the file.

Check that everything works (the first run downloads a lot):

```bash
./gradlew :domain:test :app:verifyRoborazziDebug
```

No emulator is needed for this. Robolectric runs the Android parts on your computer.

## Run the app

```bash
./gradlew :app:installDebug      # needs a running emulator or a device
```

The app starts in **fake mode**: no server needed. Try the promo code `SAVE10` (10% off from $20.00). In fake mode the travel mug is always out of stock, so you can see an error message.

**Live mode** talks to the PulseOrder server in [`../pulseorder-spring-boot`](../pulseorder-spring-boot/README.md). Start it there with `./gradlew dev`, then:

```bash
TOKEN=$(curl -s localhost:8080/dev/login -H 'Content-Type: application/json' \
  -d '{"username":"ana","password":"ana-pass"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')
./gradlew :app:installDebug -Ppulsecart.mode=live -Ppulsecart.accessToken=$TOKEN
```

- The address is `http://10.0.2.2:8080/`: this is how the emulator reaches your computer. Change it with `-Ppulsecart.baseUrl=...` (end it with a slash).
- The app has no login screen. The token is built into the debug app. That is fine for practice and wrong for a real app.
- The practice server never sends 429 and has no `/api/auth/refresh`. You test those two with MockWebServer.

## Layout

```text
domain/                    pure Kotlin, no Android, tests use JUnit (Jupiter)
  PriceCalculator.kt       prices and promo codes, with an injected Clock
  CheckoutUseCase.kt       turns the cart into an order, reuses the idempotency key on a retry
  Ports.kt, Models.kt      the interfaces and data the domain needs
app/                       Android, tests use JUnit 4 (Robolectric, Compose and Room rules need it)
  data/                    Room, migration 1 -> 2, Retrofit, token refresh, FakeShop
  ui/                      ShopViewModel (StateFlow) and Compose screens
  PulseCartApp.kt          builds all objects by hand (AppContainer)
  schemas/                 the database schemas Room exported, for the migration test
  src/test/                the worked examples and YOUR tests
  src/test/screenshots/    the expected pictures
bugs/                      spoiler: the seeded bugs
solution/                  spoiler: the model tests
```

Why it is built this way:

- **Room 2.8, not Room 3.** Most apps you will meet at work use Room 2, and its `MigrationTestHelper` runs on Robolectric. Room 3 is stable, but has a new package name and other migration classes. The ideas are the same.
- **Dependency injection by hand.** One small class builds everything. Hilt would add a plugin and test rules, and nothing here needs them.
- **Robolectric uses Android 16 (SDK 36)**, set in `app/src/test/resources/robolectric.properties`. The app itself targets 37.

| Tool | Version | Tool | Version |
|---|---|---|---|
| Gradle | 9.7.1 | Compose BOM | 2026.12.00 |
| Android Gradle Plugin | 9.5.3 | Room | 2.8.5 |
| Kotlin | 2.4.21 | Retrofit / OkHttp | 3.0.0 / 5.5.1 |
| JUnit in `domain` / `app` | 6.1.3 / 4.13.2 | Robolectric | 4.18.1 |
| Turbine | 1.2.1 | Roborazzi | 1.83.0 |

All versions are in `gradle/libs.versions.toml`.

## Worked examples: read these first

| Layer | File |
|---|---|
| Domain | `domain/src/test/.../PriceCalculatorTest.kt` |
| ViewModel | `app/src/test/.../ui/ShopViewModelTest.kt` |
| Network | `app/src/test/.../data/HttpShopTest.kt` |
| Database | `app/src/test/.../data/CartDaoTest.kt` |
| Migration | `app/src/test/.../data/MigrationTest.kt` |
| Compose UI | `app/src/test/.../ui/CatalogScreenTest.kt` |
| Screenshot | `app/src/test/.../ui/CatalogScreenshotTest.kt` |

`Fakes.kt` and `MainDispatcherRule.kt` in `app/src/test` are helpers for your tests.

Run one test class:

```bash
./gradlew :domain:test --tests '*PriceCalculatorTest*'
./gradlew :app:testDebugUnitTest --tests '*HttpShopTest*'
```

## Tests to write

Add to the example files or make new ones. The number is the lesson that teaches it. The examples pass on purpose with all 12 bugs, so every catch is yours.

### Domain (`domain/src/test`)

- [ ] The promo starts and ends at the right moment. Test just before, exactly at and just after both ends. (0002, 0004)
- [ ] The smallest amount for the promo: one cent below, exactly, one cent above. (0002)
- [ ] The discount when 10% is not a whole number of cents, for example $20.05. (0002)
- [ ] No code, an unknown code, small letters, spaces around the code. One parameterized test can hold several. (0005)
- [ ] Checkout with an empty cart never calls the server. (0006)
- [ ] The cart is emptied after an accepted order and kept after a failed one. (0006)
- [ ] A retry of the same order sends the same key. A changed cart gets a new key. (0006)
- [ ] Optional: for many random carts, the total is never below zero and never above the subtotal. (0008)

### ViewModel (`app/src/test/.../ui`)

- [ ] The catalog fails, the user tries again and sees the products. (0007)
- [ ] A promo code changes the price in the state. (0007)
- [ ] After a failed order the state has the failure, and the user can order again. (0007)
- [ ] Two quick taps on "Place order" send one order. Hint: the server must be slow for this test to mean anything, see `delayMillis` in `FakeOrders`. (0007)

### Network (`app/src/test/.../data`)

- [ ] 401, then a refresh, then the same order again with the new token and the same key. (0010)
- [ ] The new token is refused too: the result is `SignedOut`, after exactly three requests. Give `createPulseOrderApi` a short `timeoutMillis`, so a wrong app fails fast. (0010)
- [ ] 429 with `Retry-After: 7`, and 429 without the header. (0010)
- [ ] 400 with a problem+json body, 402, 409, and a 502 with an HTML page. (0010)
- [ ] The server never answers. (0010, 0015)

### Database (`app/src/test/.../data`)

- [ ] The same product added twice is one line with quantity 2. (0009)
- [ ] Quantity 0 removes the line and leaves the others. (0009)
- [ ] The Flow sends a new list after a change. (0007, 0009)
- [ ] The migration keeps prices like 19.99 exact. (0009)

### Compose UI (`app/src/test/.../ui`)

- [ ] "Place order" is disabled for an empty cart. (0011)
- [ ] The + and − buttons ask for the right quantity. (0011)
- [ ] Each failure shows its message. Start with the rate limit, which has a number in it. (0011)
- [ ] The whole way from the catalog to "Order confirmed": `ShopApp` with a real ViewModel and fakes. (0011)
- [ ] A screen reader can tell the "Add" buttons apart. (0019)
- [ ] The touch area of the + and − buttons is at least 48 dp. (0019)

### Screenshots (`app/src/test/.../ui`)

- [ ] The catalog in the dark theme. (0012)
- [ ] The cart with text at 200%. (0012)
- [ ] The catalog from right to left. (0012)

A new screenshot test needs its expected picture first:

```bash
./gradlew :app:recordRoborazziDebug   # writes the pictures. LOOK at them before you commit them
./gradlew :app:verifyRoborazziDebug   # fails when the app looks different
```

`record` accepts whatever the app draws today, also a bug. When `verify` fails, the comparison is in `app/build/outputs/roborazzi`. Pictures can differ a little between macOS and Linux, so a team records them on one system, usually the CI server.

### On a device (optional, `app/src/androidTest`)

- [ ] One UI Automator test that buys one product. The test tags are resource ids: `By.res("open_cart")`. Run it with `./gradlew :app:connectedDebugAndroidTest`. (0016)
- [ ] The same journey in Maestro is part of [`../shoppulse-e2e`](../shoppulse-e2e/README.md). (0017)
- [ ] Start-up time with Macrobenchmark needs its own module and a real device. Only do this if you want the practice. (0020)

## Bug hunt

```bash
./bug-hunt.sh          # all 12 bugs, about 2 minutes
./bug-hunt.sh 03 11    # only these two
```

First it checks that all your tests pass without a bug. Then it prints one line for each bug:

- `CAUGHT`: at least one test failed. The line names the first one.
- `MISSED`: all tests passed although the app was broken. The name of the bug says where to look, not what is wrong.
- `ERROR`: the build broke, so no test found anything.

To try one bug by hand, add `-Pbug=NN` to a Gradle command, for example `./gradlew :domain:test -Pbug=01`. Bugs are built in `build/bugs/NN`, so your normal build stays clean.

If you stay stuck on a bug: write down what you tried, compare the file in `bugs/` with the original, and write the test. Then run the hunt again. To see the model tests at work, use `./bug-hunt.sh --solution`.

If you do change the app code, the copies in `bugs/` do not follow.

## Done when

- [ ] `./gradlew :domain:test :app:verifyRoborazziDebug` passes, twice in a row.
- [ ] `./bug-hunt.sh` says `Caught 12 of 12`, without `--solution`.
- [ ] You can say for each caught bug why this layer was the right place for the test.
- [ ] No test uses `Thread.sleep`, a real server or the real date for a promo.
- [ ] Every test name says what should happen.
- [ ] You looked at every recorded screenshot.
- [ ] You compared your tests with `solution/` and wrote down one thing you would do differently.

## What you may say on your CV

Only what you did, and that it was a practice project. For example, when the list above is done:

- "Wrote the local test suite for a small Android practice app (Compose, Room, Retrofit): JUnit, Turbine, MockWebServer, Robolectric, Roborazzi."
- "The suite caught all 12 bugs that were seeded in the app, from promo dates to a database migration."
- "Tested token refresh, rate limits and safe retries (idempotency keys) against a local mock server."

Do not say that you built the app, that it had real users, or that this was work for a company. Do not add numbers you did not measure. In an interview, expect the question "show me a bug your test caught", and have one ready.
