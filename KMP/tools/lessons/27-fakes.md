title: Fakes before mocks
win: write a fake that behaves like the real thing and use it on every target.
minutes: 35
read: Use test doubles in Android | https://developer.android.com/training/testing/fundamentals/test-doubles
also: [Ktor MockEngine](https://ktor.io/docs/client-testing.html)
also: [Mokkery](https://mokkery.dev/)
---
MockK and Mockito build classes while the test runs. Kotlin/Native cannot do that, so they do not work in `commonTest`. Libraries such as Mokkery generate mocks with a compiler plugin. Before you add one, try a fake.

- A **mock** checks *how* it was called: "was `save()` called once with X?"
- A **fake** is a small working version: a repository that keeps notes in a list.

```kotlin
// mock: breaks when you rename a function or merge two calls, though the app still works
coVerify { repository.put(note) }

// fake: asks what users care about
assertEquals(listOf(note), repository.observe().first())
```

Tests with fakes survive refactoring because they check the **result**.

## A fake must keep the same promises

A fake that is too friendly hides bugs. If the real database emits the current list as soon as you observe it, so must the fake. If the real one sorts, so must the fake. Give it a way to fail as well, since errors are what you most need to test.

You can check the promises by running the same tests against both:

```kotlin
abstract class NoteStoreContract {
    abstract fun store(): NoteStore
    @Test fun emits_after_a_write() = runTest { /* uses store() */ }
}
class FakeNoteStoreTest : NoteStoreContract() { override fun store() = FakeNoteStore() }
class RoomNoteStoreTest : NoteStoreContract() { override fun store() = RoomNoteStore(memoryDatabase().notes()) }
```

Room has an in-memory mode that is quick on the JVM. FieldNotes uses it for its sync tests, so the SQL is tested too. Use the real thing where it is fast, and a fake where it is not.

## The network: test at the edge

Fake the **engine**, not the API class. With `MockEngine`, your URLs, headers, JSON and error handling all run. If you fake `NotesApi` itself, none of that is tested anywhere.

:::drill Write a fake note store that keeps the promises of the real one and can fail when you ask it to.
hint: Hold the notes in a `MutableStateFlow`. It gives you "current list, then every change" for free.
hint: Sort in one place, so that the initial list is sorted too.
hint: In a write, check `failNextWrite`, set it back to false, and throw before you change anything.
why: Throwing before the change matters. A failed write that still changed the data would teach your tests something false about the real store.
:::

:::quiz You merge two repository calls into one. The app works, but 14 tests fail. What does this say?
- The refactoring has broken something important | If behaviour is unchanged, it has not.
* The tests check calls when they should check results | Right. With fakes, a change like this breaks nothing.
- There are too few tests around the repository | There are plenty. They look at the wrong thing.
:::

:::quiz Where do you put the fake when you test `NotesApi`?
- In place of `NotesApi`, returning ready notes | Then the test runs none of the code it is meant to check.
- In front of a real test server on the internet | Slow, and it fails when the server or your network does.
* In the engine, so the rest of the code is real | Right. Only the outside world is replaced.
:::
