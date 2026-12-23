title: Test the shared screens
win: test a screen once and trust it on both phones.
minutes: 30
read: Testing Compose Multiplatform UI | https://kotlinlang.org/docs/multiplatform/compose-test.html
also: [Testing sheet](R:testing)
also: [Semantics in Compose](https://developer.android.com/develop/ui/compose/accessibility/semantics)
---
UI tests have a bad name because people write too many of them, too high up. Keep a few, test one screen at a time, and pass the state in directly.

## Find what users find

:::file 1-junior-tally/shared/src/jvmTest/kotlin/dev/tally/M4HabitsScreenTest.kt | @Test fun rows_have_plurals | }

The test looks for text and spoken labels, the same semantics tree that a screen reader uses. If a test cannot find your button, a blind user cannot either. Use `testTag` only when there is really nothing to read.

The screen receives plain state, so there is no ViewModel, no database and no waiting.

## Where do they run?

Compose UI tests can live in `commonTest` and run on the desktop JVM and on an iPhone simulator. This course keeps them in `jvmTest` for speed. They check logic such as "the button is disabled when the field is blank". They do **not** check how Android's keyboard or iOS text selection behaves.

## What to test where

| Question | Test |
|---|---|
| Is the calculation right? | plain unit test, many of them |
| Does the ViewModel produce the right states? | `runTest` and Turbine |
| Does the screen show and report correctly? | Compose UI test, a few per screen |
| Does the app work on a phone? | one short walk through the main task, per platform |

For the last row, [Maestro](https://maestro.dev) drives both apps from one simple file. A test that signs in, adds a note and sees it in the list catches wiring mistakes that no unit test can.

:::gaps check that Add works and clears the field
```kotlin
@Test fun adding_clears_the_field() = runComposeUiTest {
    val added = mutableListOf<String>()
    [[setContent]] { HabitsScreen(HabitsState(false), { added += it }, {}, {}) }

    onNodeWithTag("new_habit").[[performTextInput||performTextReplacement]]("Stretch")
    onNodeWithText("Add").[[performClick]]()

    assertEquals(listOf("Stretch"), added)
    onNodeWithText("Add").[[assertIsNotEnabled]]()
}
```
hint: First show the screen, then type, then tap.
hint: After adding, the field is empty again, so the button must be off.
why: The last line proves the field was cleared, in terms of what the user sees. It does not care how the text is stored.
:::

:::quiz A test cannot find your icon button by any label. What is the best fix?
- Add a test tag, so that the test can find it | The test passes, and the button is still silent for a screen reader.
* Add a content description that says what it does | Right. It fixes the test and the accessibility problem together.
- Find it by its position on the screen instead | Any change to the layout breaks the test.
:::

:::quiz Which bug can only a test on a real phone or simulator catch?
- The Add button stays enabled on an empty field | A fast screen test sees that.
- The streak is off by one after a missed day | A unit test finds this in a millisecond.
* The keyboard covers the field you are typing in | Right. The keyboard belongs to the system, so the system must be there.
:::

:::steps Do it now
- Write one screen test for the FieldNotes editor: when `lostText` is set, it is shown and can be dismissed.
- Break the screen on purpose and check that the test notices.
:::
