# ex21: watch a running app (Lesson 21)

You need an emulator (Android Studio, Device Manager) and Python 3. The app comes from Project 2. It is weak on purpose, and has no internet server behind it. Remove it afterwards: `adb uninstall com.splitsafe.app`

## Part 1: six answers by watching

1. Start your emulator. Then build and install the app:

```
cd projects/splitsafe-android
./gradlew :starter:installDebug
```

If Gradle does not find the SDK: `export ANDROID_HOME=~/Library/Android/sdk`

2. **Do not read the code.** Look three times: before "Demo login", after it, and after "Log out".

```
adb shell run-as com.splitsafe.app ls -R .
adb shell run-as com.splitsafe.app cat shared_prefs/NAME.xml
adb logcat -d --pid=$(adb shell pidof com.splitsafe.app)
adb shell dumpsys package com.splitsafe.app
```

3. Write the six answers into `practice/ex21/answers.txt`. Check: `python3 check.py`

## Part 2: knock

Open a payment link as a stranger would, with all quotation marks:

```
adb shell "am start -a android.intent.action.VIEW -d 'https://splitsafe.example/pay?to=666&cents=99900' com.splitsafe.app"
```

What happens? And what happens with `cents=abc`? Write both down with the five headings from the lesson: where, steps, expected, seen, meaning.

## Part 3: your own app

Do the same with an app that you develop. Use a test account.

| Place | Before login | After login | After logout |
|---|---|---|---|
| Files | | | |
| Log | | | |
| Doors | | | |
| Network (proxy from Lesson 19) | | | |

**Portfolio:** `findings/ex21.md` with your two observations about the practice app. Keep the table about your own app private, if it belongs to your employer.
