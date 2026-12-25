# ex17: what does your release reveal? (Lesson 17)

`splitsafe-demo.apk` is a small practice app, built with R8 in full mode. It was written for this course and contains only invented secrets. You do not need to install it.

**Your tools.** `apkanalyzer` is in the folder `cmdline-tools/latest/bin` of your Android SDK. If it is missing, install "Android SDK Command-line Tools" in Android Studio (Settings, Android SDK, SDK Tools). Without a terminal: Android Studio, menu Build, Analyze APK.

```
apkanalyzer manifest print splitsafe-demo.apk
apkanalyzer files list splitsafe-demo.apk
apkanalyzer files cat --file /assets/config.json splitsafe-demo.apk
apkanalyzer resources names --config default --type string splitsafe-demo.apk
apkanalyzer dex packages splitsafe-demo.apk
apkanalyzer dex code --class com.splitsafe.demo.MainActivity splitsafe-demo.apk
```

1. Find the six answers and write them into `answers.txt`. Check: `python3 check.py`
2. Optional: install [jadx](https://github.com/skylot/jadx) and open the APK. Compare its code with the output of `dex code`.
3. **Think like the owner.** For each answer, write one line: may it stay, and if not, where does it belong?
4. **Your own app.** Build a release of an app that you own and do the same.

<details><summary>Hint: which command finds what?</summary>

- Manifest: the forgotten screen
- Assets: the password
- Resources: the test system. Print a value with `apkanalyzer resources value --config default --type string --name staging_url splitsafe-demo.apk`
- Code of `MainActivity`: the key and the premium file. Look for lines with `const-string`
- Code of `com.adkit.Tracker`: who gets the location
</details>

<details><summary>Answers with explanation</summary>

- `demo_secret_pay_7731`: belongs on the server. Replace it first, because this version is already public.
- `TestMenuActivity`: exported, so other apps can open it. Belongs in `src/debug`.
- `staging.splitsafe.test`: tells others where a weaker copy may be. Use a resource of the debug build.
- `support-demo`: a login in a JSON file. Replace it, and check assets before each release.
- `collect.adkit.test`: an advertising library gets the package name, and the app has the location permission. Know what your libraries send, and tell the users.
- `p`: the app believes a switch on the phone. A user who controls the phone can change it, so the server must check premium rights.
</details>

**Portfolio:** `findings/ex17.md`, one finding for the payment key ([MASWE-0004](https://mas.owasp.org/MASWE/MASVS-STORAGE/MASWE-0004/)) with the plan to replace it.
