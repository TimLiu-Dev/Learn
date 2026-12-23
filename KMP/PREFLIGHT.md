# Setup

About 30 minutes, most of it waiting. Do it once.

## What this Mac still needs

Checked on 23 December 2026.

| Tool | State | To do |
|---|---|---|
| Android Studio | installed | nothing |
| Android SDK | installed, with platform 37.2 | nothing |
| Xcode 27.3 | installed | **accept the licence, step 1** |
| Selected developer tools | Command Line Tools | **select Xcode, step 1** |
| Java for Gradle | the default `java` is 26 | **use Android Studio's, step 2** |

## 1. Xcode

These two ask for your Mac password, and the second shows Apple's licence for you to read and accept.

```bash
sudo xcode-select -s /Applications/Xcode.app/Contents/Developer
sudo xcodebuild -license
```

Then install the simulator:

```bash
xcodebuild -downloadPlatform iOS
```

Check it. The command should print a path that ends in `.sdk`:

```bash
xcrun --sdk iphonesimulator --show-sdk-path
```

Kotlin has to support your Xcode version. If a build warns about that, look in the [compatibility guide](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html).

## 2. Java

Android Studio brings its own Java, and it works with the projects here. Add this to `~/.zshrc` and open a new terminal:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

Xcode does not read `~/.zshrc`. If its build says that it cannot find Java, set the path for your whole login session and restart Xcode:

```bash
launchctl setenv JAVA_HOME "/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

## 3. Android Studio

Install the **Kotlin Multiplatform** plugin under *Settings > Plugins*. It lets you start the iPhone app from Android Studio.

## 4. Prove that it works

```bash
cd projects/1-junior-tally
./gradlew :shared:jvmTest -Psolutions
```

It should end with `BUILD SUCCESSFUL`. The first run downloads a lot. Then the same for the iPhone:

```bash
./gradlew :shared:iosSimulatorArm64Test -Psolutions
```

Last, open `projects/1-junior-tally/iosApp/iosApp.xcodeproj` in Xcode, choose a simulator and press Run.

If something fails, paste the lines that start with `e:` and the part after *What went wrong* to your teacher.

## 5. Later, when you need it

- For your own iPhone, a free Apple account is enough. TestFlight and the App Store need the paid Apple Developer Program.
- Google Play needs a developer account with a one-time fee. New personal accounts must run a closed test before their first release, so create it a few weeks before you want to publish.

Now start with [lesson 1](lessons/0001-the-shape-of-a-kmp-project.html).
