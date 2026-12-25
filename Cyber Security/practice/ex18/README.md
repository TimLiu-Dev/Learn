# ex18: a vault for the token (Lesson 18)

Run the commands in the `practice` folder.

## Part 1: the vault

1. **Read** `ex18/starter/src/main/kotlin/ex18/TokenVault.kt`. Which promises in the comment does the code break?
2. **Run:** `./gradlew :ex18:starter:test`
3. **Repair** it with AES in GCM mode, and the key from `KeyHolder`. Lesson 4 has all you need. The tag and the additional data (AAD) do most of the work.
4. **Compare** with `ex18/solution/`.

`KeyHolder` stands for the Android Keystore, because it does not exist on a computer. In an app, only this class changes.

## Part 2: look into your own app

You need an emulator and a debug build of an app that you own. Replace `com.example.app`:

```
adb shell run-as com.example.app ls -R .
adb shell run-as com.example.app cat shared_prefs/NAME.xml
adb logcat -d | grep -i -E "bearer|token|password"
```

`run-as` works only with a debuggable build, which is one more reason why a release must not be debuggable.

1. Log in, use the app, and list which personal data lies where.
2. Open the app overview. What does the preview show?
3. Log out. Look again. What is still there?

**Questions for your notes**

- In the solution, each login creates a new key. What would be the disadvantage if the vault kept ten tokens?
- What does this vault not protect against? Write one honest sentence that you could put into a design document.

**Portfolio:** `findings/ex18.md`: one table, one line per place, with your judgement. Black out real tokens.
