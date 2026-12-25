# Shop tests in Kotlin: API, SQL, Selenium and Appium

Practice project for lessons [0033](../../lessons/0033-api-automation-rest-assured-sql.html) (API and SQL),
[0017](../../lessons/0017-appium-vs-maestro-mobile-e2e.html) (Appium) and [0018](../../lessons/0018-playwright-web-and-api-e2e.html) (Selenium).
Many job adverts for test engineers name exactly these four tools, and a take-home task often looks like this project.

The tests are **black box**: they know the running system only from outside. The apps are the two neighbour folders,
[PulseOrder](../pulseorder-spring-boot/README.md) and [PulseCart](../pulsecart-android/README.md). Keep the three folders side by side.

| Exercise | Lesson | Command | What must run | You need |
|---|---|---|---|---|
| 1. API and database | 0033 | `./gradlew apiTest` | PulseOrder | JDK 21 or newer |
| 2. SQL | 0033 | `./gradlew sqlTest` | nothing | JDK 21 or newer |
| 3. Selenium | 0018 | `./gradlew webTest` | PulseOrder | Google Chrome |
| 4. Appium | 0017 | `./gradlew mobileTest` | emulator, Appium server | Node 22.22 or newer, Android SDK |

In each test class the first test is given and passes. The others say `@Disabled("your turn")`: remove the annotation and write the test.
Model answers are in `solution/`. Look only after your own try. `-Psolution` runs them too.

## 1. API and database (REST Assured)

```bash
(cd ../pulseorder-spring-boot && ./gradlew dev)    # terminal 1, wait for "DEV SERVER"
./gradlew apiTest                                  # terminal 2: 2 passed, 10 skipped
```

Work in `src/test/kotlin/com/shoptests/api/OrderApiTest.kt`, then `db/OrderRowsTest.kt`. The rules to test are in the PulseOrder README
under "What the app promises". `support/Shop.kt` signs you in, `support/Database.kt` runs a query.

Then let the seeded bugs judge your tests. The script starts and stops its own server:

```bash
./bug-hunt.sh          # the 7 bugs that can be seen from outside, about 2 minutes
./bug-hunt.sh 08 11    # only these two. Both are visible only in the database
```

The given tests alone catch 0 of 7. The other five bugs of PulseOrder need tests inside the service: the boundary at 20.00 is cheaper
there, and nobody sees a race or an extra SQL statement from outside.

- [ ] all tests are written and green, twice in a row
- [ ] 7 of 7 bugs caught

## 2. SQL

Eight tasks from simple to interview level: `sql/1.sql` to `sql/8.sql`. The data is in `sql/practice-data.sql`. Some rows are wrong on
purpose. Write your query under the comment, then:

```bash
./gradlew sqlTest      # empty files are skipped, wrong answers show what was expected
```

New to SQL? Do chapters 2.5 to 2.7 of the [PostgreSQL tutorial](https://www.postgresql.org/docs/current/tutorial-sql.html) first.

- [ ] 8 of 8 pass
- [ ] you can explain task 3 (`LEFT JOIN`) and task 4 (`HAVING`) without looking

## 3. Selenium

You already have the same tests in Playwright. Selenium is older and still in very many projects. The main difference: it does not wait
by itself.

```bash
./gradlew webTest               # needs PulseOrder. 1 passed, 2 skipped
HEADED=1 ./gradlew webTest      # shows the browser
```

- [ ] the two open tests in `web/AdminPageTest.kt`
- [ ] remove one `wait.until(...)` and see what happens. Then put it back

## 4. Appium

```bash
npm install -g appium                          # once
appium driver install uiautomator2             # once
(cd ../pulsecart-android && ./gradlew :app:assembleDebug)
appium                                         # terminal 1. ANDROID_HOME must be set, e.g. ~/Library/Android/sdk
./gradlew mobileTest                           # terminal 2, with a running emulator: 1 passed, 1 skipped
```

- [ ] the open test in `mobile/CheckoutTest.kt`: a sold-out product
- [ ] compare it with the Maestro flow in [`../shoppulse-e2e`](../shoppulse-e2e/README.md). Which one would you keep, and why?

## If something fails

| You see | Do this |
|---|---|
| `Connection refused` in `apiTest` or `webTest` | PulseOrder is not running: `./gradlew dev` in its folder |
| `Connection refused` ... `4723` | the Appium server is not running |
| `Neither ANDROID_HOME nor ANDROID_SDK_ROOT ...` | set `ANDROID_HOME` in the terminal that starts Appium |
| an `apiTest` fails only sometimes | does another test change the same stock? Compare before and after inside one test, and use your own order id |

## What was checked (2026-12-24, macOS)

All four tasks ran with the given tests and the model answers: against PulseOrder, Chrome, and Appium 4.1 with an Android 14 emulator.
Bug hunt: 0 of 7 with the given tests, 7 of 7 with the model answers.
