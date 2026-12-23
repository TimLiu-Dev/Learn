title: Reach platform APIs
win: call an Android and an iOS API from shared code without making it hard to test.
minutes: 40
read: Use platform-specific APIs | https://kotlinlang.org/docs/multiplatform/multiplatform-connect-to-apis.html
also: [Expected and actual declarations](https://kotlinlang.org/docs/multiplatform/multiplatform-expect-actual.html)
also: [Interoperability with Swift and Objective-C](https://kotlinlang.org/docs/native-objc-interop.html)
---
Shared code sometimes needs something only the platform has: battery level, secure storage, a file path. There are two ways in. Try them in this order.

## First choice: an interface

Common code says what it needs. Each platform supplies an implementation, and you pass it in when the app starts.

```kotlin commonMain
interface PowerReader {
    fun batteryPercent(): Int
    fun isCharging(): Boolean
}
```

```kotlin androidMain
class AndroidPowerReader(private val context: Context) : PowerReader {
    private val battery get() = context.getSystemService(BatteryManager::class.java)
    override fun batteryPercent() = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    override fun isCharging() = battery.isCharging
}
```

```kotlin iosMain
class IosPowerReader : PowerReader {
    private val device = UIDevice.currentDevice.apply { batteryMonitoringEnabled = true }
    // -1.0 means unknown. The simulator always says that.
    override fun batteryPercent() = (device.batteryLevel * 100).toInt().coerceAtLeast(0)
    override fun isCharging() = device.batteryState == UIDeviceBatteryState.UIDeviceBatteryStateCharging ||
        device.batteryState == UIDeviceBatteryState.UIDeviceBatteryStateFull
}
```

Look at the iOS file. It is **Kotlin**, calling Apple's API. Kotlin/Native comes with bindings for Apple's Objective-C and C frameworks. APIs written only in Swift are not included. For those you write the class in Swift, make it conform to the exported interface, and pass it to Kotlin.

Tests can pass a fake `PowerReader` that says 5%. No phone needed.

## Second choice: expect and actual

```kotlin
// commonMain
expect fun platformName(): String
// androidMain
actual fun platformName() = "Android ${Build.VERSION.SDK_INT}"
// iosMain
actual fun platformName() = UIDevice.currentDevice.systemName()
```

The compiler checks that every target has an `actual`. It is good for small functions and constants. The weakness is that a target has exactly **one** actual, so a test cannot replace it. Kotlin still marks expected *classes* as Beta, while functions are stable.

:::note A rule of thumb
Would a test ever want a different answer? Use an interface. Is it one fixed fact about the platform? Use `expect fun`.
:::

:::drill Decide when a background sync may run. The platform values arrive through interfaces, so you can test low battery in a millisecond.
hint: Write the rules in the order the comment lists them. The first match wins.
hint: `when { !network.isOnline -> ... }` with no argument reads like the list of rules. In this drill the values are properties, so there are no brackets. See `Given.kt`.
why: The policy has no idea whether it runs on Android or iOS. Every platform detail stays behind two interfaces.
:::

:::quiz You need secure token storage, and tests must run without a phone. Which do you choose?
* An interface with one class for each platform | Right. Tests pass an in-memory version, and the real ones use Keystore and Keychain.
- An `expect class` with an `actual` per platform | It compiles, but tests get the real one, which needs a device. Expected classes are also Beta.
- An `if` in common code that checks the platform | Common code cannot reference Keystore or Keychain in either branch.
:::

:::quiz An SDK for iOS is written only in Swift. How can shared Kotlin use it?
- Import it in `iosMain` like any Apple framework | Kotlin's bindings read Objective-C and C headers. A Swift-only API has none.
- Rewrite the SDK in Kotlin inside `iosMain` | Possible in theory, and a large job you would then maintain for ever.
* Implement a Kotlin interface in Swift, pass it in | Right. Swift can conform to the exported interface, so the dependency points the right way.
:::
