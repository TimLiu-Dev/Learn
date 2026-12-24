title: Store secrets properly
win: keep a login token in Keystore and Keychain and say what that protects.
minutes: 35
read: Android Keystore system | https://developer.android.com/privacy-and-security/keystore
also: [Keychain services](https://developer.apple.com/documentation/security/keychain-services)
also: [Keychain](../../IOS/lessons/0041-lightweight-storage-and-keychain.html) in your iOS course
also: [Security-crypto releases](https://developer.android.com/jetpack/androidx/releases/security), which records the deprecation
---
Tokens are keys to someone's account. The app's private folder is not enough: backups copy it, and a rooted phone can read it.

:::warn EncryptedSharedPreferences is deprecated
Many tutorials and existing apps use it. The `security-crypto` library was deprecated and gets no new releases. Do not add it to new code.
:::

## The shared part is an interface

:::file 2-mid-fieldnotes/shared/src/commonMain/kotlin/dev/fieldnotes/remote/Remote.kt | interface TokenStore | }

## Android: the key stays in hardware

Android Keystore does not store your token. It stores a **key** that your app can use but never read. You encrypt the token with it and save the result in a normal file.

:::file 2-mid-fieldnotes/shared/src/androidMain/kotlin/dev/fieldnotes/platform/AndroidPlatform.kt | override suspend fun write(tokens | }

AES-GCM needs a new random *IV* (starting value) for every encryption. The cipher creates it, and you store it in front of the data. It is not secret. Reusing one would be a serious weakness.

The file lives in `noBackupFilesDir`. A backup restored on another phone could never be decrypted, since the key does not travel.

`AtomicFile` keeps the old file until the new one is complete. A plain write that is interrupted leaves half a file.

If decryption fails, treat the user as signed out. Keys do disappear, and a crash at every start is worse than one more login.

## iOS: the Keychain stores it for you

The Keychain is a small encrypted database run by the system. You choose **when** an item can be read:

| Setting | Readable | Use for |
|---|---|---|
| `WhenUnlocked` | while the phone is unlocked | things needed on screen |
| `AfterFirstUnlock` | from the first unlock after a restart | tokens for background sync |
| add `ThisDeviceOnly` | never restored on another phone | almost every token |

With `WhenUnlocked`, background sync at night fails, because the phone is locked. It is a classic bug that never happens on a developer's desk.

The Kotlin code calls C functions and must release what it creates. Read `KeychainTokenStore.kt` slowly once. Writing this file in Swift instead, behind the same interface, is a fair choice too.

:::note The Keychain survives an uninstall
Delete the app, install it again, and the token is usually still there. If a fresh install must start signed out, keep a flag in DataStore and clear the Keychain when it is missing.
:::

:::gaps encrypt with a key you never see
```kotlin
val cipher = Cipher.getInstance("AES/[[GCM]]/NoPadding")
cipher.init(Cipher.[[ENCRYPT_MODE]], key())
file.writeBytes(cipher.[[iv||getIV()]] + cipher.[[doFinal]](plainBytes))
```
hint: The mode also detects changes to the data. It is in the text above.
hint: The starting value is stored in front of the encrypted bytes.
why: To decrypt, read the first 12 bytes as the IV and pass the rest to `doFinal`. If anyone changed a single byte, GCM throws instead of returning garbage.
:::

:::quiz What does the Android Keystore actually keep for you?
- The login token itself, in an encrypted form | You encrypt and store the token. Keystore only has the key.
* A key that your app can use but cannot read | Right. On most phones it is held in secure hardware.
- A copy of your release signing certificate | That is a different thing with a similar name.
:::

:::quiz Background sync on iOS fails only at night. What is a likely reason?
* The token is readable only while unlocked | Right. The phone is locked at night. `AfterFirstUnlock` solves it.
- The Keychain is cleared by iOS every evening | iOS never does that.
- Tokens always expire at midnight, server time | They might, but then a refresh would fix it. Reading the token is what fails here.
:::
