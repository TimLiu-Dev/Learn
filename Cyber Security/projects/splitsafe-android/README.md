# Project 2: harden the SplitSafe Android app

The guide with all stages is [Lesson 23](../../lessons/0023-project-2-android-hardening.html). This page is only for looking things up.

| Path | What it is |
|---|---|
| `starter/` | A small Android app with weak spots. Your work |
| `judge/` | 19 tests with Robolectric: 4 honest users, 15 attacks. They run on your computer, without a device |
| `check_release.py` | Builds the release, and looks into the finished APK. 7 checks |
| `solution/` | One possible solution. Look at it at the end |

```
./gradlew :starter:testDebugUnitTest     # the attacks
python3 check_release.py                 # the finished APK
python3 check_release.py solution
```

You need the Android SDK with platform 37, and the "Android SDK Command-line Tools" (SDK Manager in Android Studio). If Gradle does not find the SDK: `export ANDROID_HOME=~/Library/Android/sdk`, or open this folder once in Android Studio.

**What was tested:** both commands on a Mac with JDK 26 and Android Gradle Plugin 9.5.3. In the starter, 17 of the 19 tests and all 7 release checks fail. In the solution, everything passes. Both versions were also started on an emulator with Android 14: login with the real Keystore, logout, and the payment link behave as described. The app was not tried on a real phone. The unit tests replace the Android Keystore, because it does not exist on a computer.

The app, its server and all keys are invented. `splitsafe.example` is a reserved name, so links to it can never be verified on a real device.
