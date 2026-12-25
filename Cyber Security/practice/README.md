# Practice on your own computer

One folder per lesson: `ex01` belongs to Lesson 1. Start with the `README.md` inside it.

- `starter/` is yours to change.
- `judge/` holds the tests that check your work. They give the answer away, so look for the bugs first.
- `solution/` is one good answer.
- `findings/` is where you save your reports. They become your portfolio.

For Kotlin exercises you need JDK 21 or newer (`java -version`). Gradle downloads itself on the first run:

```sh
./gradlew :ex01:starter:test
```

Practice servers listen on `127.0.0.1`, so nobody else on your network can reach them. Never put them on the internet: they are broken on purpose.
