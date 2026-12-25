# PulseCart Android (Project 1)

The milestone project of [Lesson 0013](../../lessons/0013-project-1-senior-dev-suite.html).

PulseCart is a small shop app: catalog, cart, checkout, "Order confirmed". **The app is finished and works. Your job is to write its tests.** You get one worked example per layer and a list of tests to write. Then `./bug-hunt.sh` puts 12 bugs into the app, one at a time, and tells you which ones your tests catch.

**The target for Project 1 is 11 of 12.** Bug 11 needs a kind of test that [Lesson 0019](../../lessons/0019-accessibility-testing-a11y.html) (accessibility) teaches. You come back for it then.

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
  support/                 one old XML screen, "Contact support", to practise Espresso (lesson 0016)
  PulseCartApp.kt          builds all objects by hand (AppContainer)
  schemas/                 the database schemas Room exported, for the migration test
  src/test/                the worked examples and YOUR tests
  src/test/screenshots/    the expected pictures
bugs/                      spoiler: the seeded bugs
solution/                  spoiler: the model tests
```

Why it is built this way:

- **Room 2.8, not Room 3.** Most apps you will meet at work use Room 2, and its `MigrationTestHelper` runs on Robolectric. Room 3 is stable, but has a new package name and other migration classes. The ideas are the same.
- **Database tests run on Robolectric.** Google recommends something else for Room: [run these tests on a device](https://developer.android.com/training/data-storage/room/testing-db), or on your computer with Room KMP, and it does not recommend Robolectric for them. The risk: SQLite on your computer can be another version than SQLite on a phone. We use Robolectric because it needs no emulator and takes seconds, so you can run the tests, and the whole bug hunt, all the time. One line to remember: *Robolectric for quick feedback while you write, a device for the last word before a release.*
- **Dependency injection by hand.** One small class builds everything. Hilt would add a plugin and test rules, and nothing here needs them.
- **Robolectric uses Android 16 (SDK 36)**, set in `app/src/test/resources/robolectric.properties`. The app itself targets 37.

| Tool | Version | Tool | Version |
|---|---|---|---|
| Gradle | 9.7.1 | Compose BOM | 2026.12.00 |
| Android Gradle Plugin | 9.5.3 | Room | 2.8.5 |
| Kotlin | 2.4.21 | Retrofit / OkHttp | 3.0.0 / 5.5.1 |
| JUnit in `domain` / `app` | 6.1.3 / 4.13.2 | Robolectric | 4.18.1 |
| Turbine | 1.2.1 | Roborazzi | 1.83.0 |
| Espresso | 3.7.0 | Pact JVM | 4.7.7 |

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
| Contract, with [lesson 0014](#contract-test-with-pact-lesson-0014) | `app/src/test/.../data/CatalogPactTest.kt` |
| Old XML screen, with [lesson 0016](#espresso-an-old-xml-screen-lesson-0016) | `app/src/test/.../support/SupportScreenTest.kt` |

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

After lesson 0019, not needed for Project 1:

- [ ] A screen reader can tell the "Add" buttons apart. This one catches bug 11. (0019)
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

## Contract test with Pact (lesson 0014)

The app and the server are built by different teams. A **contract** says which requests the app sends and which answers it needs. You run both sides: the app (the *consumer*) writes the contract, the server (the *provider*) checks itself against it. You need the project [`../pulseorder-spring-boot`](../pulseorder-spring-boot/README.md) next to this one. You do not need to start the server.

**1. Read and run the worked example** `data/CatalogPactTest.kt`:

```bash
./gradlew :app:testDebugUnitTest --tests '*PactTest*'
```

Expected: `BUILD SUCCESSFUL`, and a new file `app/build/pacts/PulseCartAndroid-PulseOrder.json`. Open it. It holds the request, the example answer and the rules ("any text", "any whole number"). Every test run writes the file again, so always use this command before you go to the server side.

**2. Check the server against it:**

```bash
cd ../pulseorder-spring-boot
./gradlew pactTest
```

Expected: `PulseCartAndroid - a request for the catalog PASSED`. [Its README](../pulseorder-spring-boot/README.md#contract-test-with-pact-lesson-0014) explains this side.

**3. Your tasks:**

- [ ] Add a second request to the contract: an order for a product that is sold out. The server answers 409, and the app must turn that into `OrderResult.OutOfStock`. Make `data/OrderPactTest.kt`, with `.given("MUG-1 is sold out")`. Three hints: a POST needs `.body("...", "application/json")`, the app sends the header `Idempotency-Key`, and it reads only the status of this answer, so the contract asks for no body.
- [ ] Run `pactTest` again. It fails: `Did not find a test class method annotated with @State("MUG-1 is sold out")`. The server does not know this sentence yet. Add the `@State` method there.
- [ ] Break the server on purpose and see the contract catch it: step 3 in the README of PulseOrder.

Why not a 401 answer? The app reacts to a 401 with a second request, the token refresh. You test that with MockWebServer (lesson 0010).

At work the two teams rarely have their code in neighbour folders. They share contracts through a **Pact Broker**, a small server that stores the contracts and knows which versions fit together. Lesson 0014 uses the JUnit 5 form of Pact (`@PactConsumerTest`). This module uses JUnit 4, so here it is a rule (`PactProviderRule`) and `@PactVerification`. The contract itself is written in the same way.

Model answer: `solution/app/.../data/ModelOrderPactTest.kt`. To run both model sides, add `-Psolution` to both commands.

## Espresso: an old XML screen (lesson 0016)

Many apps are half old and half new: Compose for new screens, XML layouts for the rest. So this app has one old screen, "Contact support": an Activity, an XML layout and a `RecyclerView` with topics. Nothing in the app links to it. To see it, start an emulator and open it from the terminal:

```bash
./gradlew :app:installDebug
adb shell am start -n com.pulsecart.android/.support.SupportActivity
```

What the screen promises:

- You choose a topic. "Topic: Payment" shows your choice.
- "Send" needs a topic, an order number and a message of at least 10 characters. Spaces at the start and the end do not count. The first thing that is missing is shown as an error.
- When everything is filled in, the error is gone and the screen says "Thank you. We will answer you about: Payment."
- Turning the phone does not lose what the user entered.

Read the worked example `support/SupportScreenTest.kt`, then run it. Robolectric runs Espresso on your computer, without an emulator:

```bash
./gradlew :app:testDebugUnitTest --tests '*Support*'
```

Your tests:

- [ ] Without a topic, and without an order number: the right error, and no "Thank you".
- [ ] Choose "Something else", the last topic, and send the form. The row is not on the screen, so `onView(withText("Something else"))` finds nothing. Use `RecyclerViewActions.actionOnItem`, it scrolls first.
- [ ] A message that is too short, then a better one: the error is gone. `not(isDisplayed())` checks that.
- [ ] Turn the phone: `screen.scenario.recreate()` does the same as Android. The topic and the message are still there.

Two extra bugs wait for these tests. They run only when you ask for them:

```bash
./bug-hunt.sh 13 14
```

Expected with only the worked example: `Caught 0 of 2`. With your tests: `Caught 2 of 2`. Model answer: `solution/app/.../support/ModelSupportScreenTest.kt`.

**The same test on a device (optional).** The test does not know that Robolectric runs it. Copy the file to `app/src/androidTest/kotlin/com/pulsecart/android/support/`, start an emulator and run `./gradlew :app:connectedDebugAndroidTest`. Test names must be written without spaces there, as in the example, because this app also supports old Android versions.

## Bug hunt

```bash
./bug-hunt.sh          # all 12 bugs, about 2 minutes
./bug-hunt.sh 03 11    # only these two
./bug-hunt.sh 13 14    # the two extra bugs of the Espresso screen
```

Without numbers it runs bugs 01 to 12. For Project 1, `Caught 11 of 12` with only bug 11 missed is the goal. After lesson 0019 it is 12 of 12.

First it checks that all your tests pass without a bug. Then it prints one line for each bug:

- `CAUGHT`: at least one test failed. The line names the first one.
- `MISSED`: all tests passed although the app was broken. The name of the bug says where to look, not what is wrong.
- `ERROR`: the build broke, so no test found anything.

To try one bug by hand, add `-Pbug=NN` to a Gradle command, for example `./gradlew :domain:test -Pbug=01`. Bugs are built in `build/bugs/NN`, so your normal build stays clean.

If you stay stuck on a bug: write down what you tried, compare the file in `bugs/` with the original, and write the test. Then run the hunt again. To see the model tests at work, use `./bug-hunt.sh --solution`.

If you do change the app code, the copies in `bugs/` do not follow.

## Done when

- [ ] `./gradlew :domain:test :app:verifyRoborazziDebug` passes, twice in a row.
- [ ] `./bug-hunt.sh` says `Caught 11 of 12`, without `--solution`, and only bug 11 is missed.
- [ ] You can say for each caught bug why this layer was the right place for the test.
- [ ] No test uses `Thread.sleep`, a real server or the real date for a promo.
- [ ] Every test name says what should happen.
- [ ] You looked at every recorded screenshot.
- [ ] You compared your tests with `solution/` and wrote down one thing you would do differently.

Later, when you did these lessons:

- [ ] Lesson 0014: both sides of the contract test pass with your second request, and you saw the server side fail.
- [ ] Lesson 0016: `./bug-hunt.sh 13 14` says `Caught 2 of 2`.
- [ ] Lesson 0019: `./bug-hunt.sh` says `Caught 12 of 12`.

## What you may say on your CV

Only what you did, and that it was a practice project. For example, when both lists above are done (before lesson 0019, write "11 of 12 bugs"):

- "Wrote the local test suite for a small Android practice app (Compose, Room, Retrofit): JUnit, Turbine, MockWebServer, Robolectric, Roborazzi."
- "The suite caught all 12 bugs that were seeded in the app, from promo dates to a database migration."
- "Tested an XML screen with Espresso, and checked the API between app and server with Pact contract tests."
- "Tested token refresh, rate limits and safe retries (idempotency keys) against a local mock server."

Do not say that you built the app, that it had real users, or that this was work for a company. Do not add numbers you did not measure. In an interview, expect the question "show me a bug your test caught", and have one ready.
