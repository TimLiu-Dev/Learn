title: Ship to TestFlight and Google Play
win: get a signed build of both apps onto someone else's phone.
minutes: 45
read: Publish your KMP application | https://kotlinlang.org/docs/multiplatform/multiplatform-publish-apps.html
also: [Sign your Android app](https://developer.android.com/studio/publish/app-signing)
also: [TestFlight](https://developer.apple.com/testflight/)
also: [Apple privacy manifests in Kotlin](https://kotlinlang.org/docs/multiplatform/multiplatform-privacy-manifest.html)
also: [Release sheet](R:release)
---
An app on your own phone is a demo. Getting it onto a stranger's phone brings you signing, versions, store rules and review, and interviewers ask about all of it.

## Signing in one minute each

**Android.** You sign an app bundle (`.aab`) with an *upload key*. Google checks it and signs the real app with a key that it stores (Play App Signing). If you lose the upload key, Google can reset it.

**iOS.** Two things together. A *certificate* says who built it. A *provisioning profile* says which app, which abilities and which devices. Choose *Automatically manage signing* and Xcode creates both. Teams keep them in a shared encrypted store, for example with fastlane match.

Never commit a keystore, a password or a `.p8` key. Git keeps them for ever, even after you delete the file.

## Versions

| | Shown to users | Must go up every upload |
|---|---|---|
| Android | `versionName` | `versionCode` |
| iOS | `MARKETING_VERSION` | `CURRENT_PROJECT_VERSION` |

Let CI set the second one from its run number. Then you never argue with "this build number was already used".

## Test the release build

R8 shrinks the Android release build and removes code that it thinks is unused. Reflection can hide a use from it. So something works in debug and crashes in release. **Install the release build and walk through the main task before you upload.**

On iOS, a release build of the framework takes minutes. That is normal: the compiler optimises the whole program.

## Before you upload

- Both stores ask what data you collect. The answer must include your libraries.
- Apple wants a *privacy manifest*, `PrivacyInfo.xcprivacy`, that gives reasons for certain APIs, such as file timestamps. Compose Multiplatform can use some, and so can other libraries. The guide below lists the reasons to give.
- New personal Play accounts must first run a closed test with a number of testers for some days. Look up the [current rule](https://support.google.com/googleplay/android-developer/answer/14151465) before you promise a date.

## Release slowly

Google Play lets you choose a percentage of users. Apple's phased release takes seven days. **Neither can take back an installed version.** You can stop and send a fix, and on iOS the fix goes through review. That is why senior engineers use flags, in [lesson 43](L43).

:::gaps sign a release without putting a secret in Git
```kotlin
signingConfigs {
    create("release") {
        [[providers]].environmentVariable("KEYSTORE_PATH").orNull?.let { storeFile = file(it) }
        storePassword = providers.[[environmentVariable]]("KEYSTORE_PASSWORD").orNull
        keyAlias = providers.environmentVariable("KEY_ALIAS").orNull
        keyPassword = providers.environmentVariable("KEY_PASSWORD").orNull
    }
}
buildTypes {
    release {
        [[isMinifyEnabled]] = true
        signingConfig = signingConfigs.getByName("[[release]]")
    }
}
```
hint: Gradle reads values from outside through one object. It works with the configuration cache.
hint: One flag turns on R8. The config has the name you gave it above.
why: CI holds the secrets and passes them in as variables. `orNull` matters: with `get()`, every build would fail on a machine without the variables, even a debug build, because Gradle reads this block each time.
:::

:::quiz The release build crashes at start. The debug build is fine. What do you suspect first?
* R8 removed or renamed something that is needed | Right. Read the stack trace with the mapping file, then add a keep rule.
- The upload key belongs to a different account | That would stop the upload, not the app.
- The version code is lower than the one before | Then it could not be installed as an update at all.
:::

:::quiz Version 2.1 deletes notes. 10% of users have it. What do you do first?
- Remove the app from the store until it is fixed | New users cannot install it, and the affected ones still have the bad version.
- Send all users an email that explains the bug | Useful later. More people are getting the bad version right now.
* Halt the rollout, then prepare a fixed version | Right. First stop the damage from growing. Then fix it and write down what happened.
:::

:::steps Do it now
- Build a signed release of FieldNotes, install it, and create, edit and sync a note.
- Put it on Google Play internal testing or TestFlight and get one other person to install it.
- No paid account yet? Install both release builds on real phones, and write down the steps you skipped.
:::
