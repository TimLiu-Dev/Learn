title: Xcode for Android developers
win: run the iPhone app and explain how Kotlin code gets inside it.
minutes: 30
read: iOS integration methods | https://kotlinlang.org/docs/multiplatform/multiplatform-ios-integration-overview.html
also: [Xcode anatomy](../../IOS/lessons/0001-xcode27-anatomy-spm-and-simctl.html) from your iOS course
also: [Direct integration in detail](https://kotlinlang.org/docs/multiplatform/multiplatform-direct-integration.html)
---
You do not need to become an iOS developer today. You need to run the app, read an error, and know what happens when you press Run.

## A small dictionary

| Android Studio | Xcode |
|---|---|
| Module | Target |
| `build.gradle.kts` | Build Settings and Build Phases |
| `AndroidManifest.xml` | `Info.plist` |
| Build variant | Configuration, chosen by a scheme |
| Emulator | Simulator |
| Logcat | Console (Cmd+Shift+C) |
| Keystore signing | Certificates and provisioning profiles |

## What happens when you press Run

1. Xcode starts the *build phases* in order.
2. The first phase is a small script. It calls Gradle.
3. Gradle compiles `shared` into `Shared.framework` for the exact device and configuration Xcode asked for.
4. Xcode compiles your Swift files, which `import Shared`, and links the framework.

These are the two lines that matter. The real script also skips Gradle when the IDE has already built the framework:

```bash Build phase: Compile Kotlin Framework
cd "$SRCROOT/.."
./gradlew :shared:embedAndSignAppleFrameworkForXcode
```

Only Xcode can run that task, because it reads variables that Xcode sets. In a terminal it fails, and that is expected. To check iPhone code quickly without Xcode, run `./gradlew :shared:compileKotlinIosSimulatorArm64`.

## The Swift side is tiny

:::file 1-junior-tally/iosApp/iosApp/iOSApp.swift | import Shared | updateUIViewController

`MainViewControllerKt` looks odd. Kotlin has functions outside classes, but Objective-C does not, so the compiler invents a class from the **file name**: `MainViewController.kt` becomes `MainViewControllerKt`.

:::warn If the framework cannot be found
Check two build settings. *User Script Sandboxing* must be **No**, or the script may not write the framework. *Framework Search Paths* must contain `shared/build/xcode-frameworks/...`. The projects here have both set.
:::

:::gaps call Kotlin from Swift
The Kotlin function `fun startApp()` is in a file called `AppSetup.kt`.
```swift
import [[Shared]]

@main
struct iOSApp: App {
    init() {
        [[AppSetupKt]].startApp()
    }
    var body: some [[Scene]] {
        WindowGroup { ContentView() }
    }
}
```
hint: The import is the framework's `baseName`.
hint: The class name is the file name plus two letters. An app's body is made of scenes.
why: Top-level Kotlin functions appear on a class named after their file. Renaming a Kotlin file can therefore break Swift code.
:::

:::quiz You changed Kotlin code and pressed Run in Xcode. Who compiles the Kotlin?
- Xcode, with a built-in Kotlin compiler | Xcode only knows Swift, Objective-C and C. It has no Kotlin compiler.
* Gradle, started by a script build phase | Right. That is why a Kotlin mistake shows up inside Xcode's build log.
- Android Studio, which must stay open for it | Android Studio is not involved. The script calls the Gradle wrapper directly.
:::

:::quiz `embedAndSignAppleFrameworkForXcode` fails when you run it in a terminal. What does that tell you?
- The framework is broken and must be rebuilt | The task never got as far as building anything.
- Your signing certificate has probably expired | Signing is not reached. The simulator does not need a certificate either.
* Nothing is wrong, since only Xcode can run it | Right. It needs variables that Xcode sets. Use a compile task to check code from a terminal.
:::

:::steps Do it now
- Finish the Xcode part of the [setup](R:setup): accept the licence and select Xcode.
- Open `projects/1-junior-tally/iosApp/iosApp.xcodeproj`, choose an iPhone simulator and press Run.
- In Build Phases, find the Kotlin script. In Build Settings, search for "sandbox".
- Add `println("Hello from Kotlin")` to `MainViewController.kt` and find it in the Xcode console.
:::
