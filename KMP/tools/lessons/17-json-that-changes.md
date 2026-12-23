title: Read JSON that will change
win: parse a server's answer so that next year's fields do not crash this year's app.
minutes: 40
read: Kotlin serialization guide | https://github.com/Kotlin/kotlinx.serialization/blob/master/docs/serialization-guide.md
also: [Polymorphism](https://github.com/Kotlin/kotlinx.serialization/blob/master/docs/polymorphism.md)
also: [JSON features](https://github.com/Kotlin/kotlinx.serialization/blob/master/docs/json.md)
---
Users do not update their apps. A server that ships today will talk to a version you built a year ago. So the important question is not "can I parse this?" but "**what happens when it changes?**"

## Three settings, three situations

| The server does this | Without help | What helps |
|---|---|---|
| adds a new field | `SerializationException` | `ignoreUnknownKeys = true` |
| leaves a field out | `MissingFieldException` | a default value on the property |
| sends an enum value you do not know | `SerializationException` | `coerceInputValues = true` and a default |

`ignoreUnknownKeys` should be on for every API you do not control. The others are decisions: a missing title can become "Untitled", but a missing id means the object is useless.

## Keep network classes at the border

```kotlin
@Serializable
internal data class NoteDto(val id: String, val title: String? = null, @SerialName("is_done") val done: Boolean = false)

internal fun NoteDto.toNote() = Note(id, title ?: "Untitled", done)
```

The DTO (data transfer object) copies the server's shape, with its odd names and nulls. `Note` has the shape your app wants. When the server renames a field, one file changes.

## A list of different things

Feeds mix types, with a field that says which is which. kotlinx.serialization can pick the class from that field by itself (`@SerialName` on a sealed hierarchy). That is right when **you** own both ends.

When you do not, one unknown type makes the **whole list** fail. Then decode in two steps:

```kotlin
val items = json.decodeFromString<List<JsonObject>>(text)   // is it a list of objects at all?
items.mapNotNull { item -> /* look at item["type"], decode this one, survive if it fails */ }
```

Now one bad event costs you one event.

:::drill Parse a feed with unknown fields, unknown types and one broken entry, and keep everything that is good.
hint: Decode to a list of `JsonObject` first, then deal with each element on its own.
hint: `item["type"]?.jsonPrimitive?.content` gives you the type. Use `when`, with `else -> FeedEvent.Unknown`.
hint: Wrap the decoding of one element in `try` and catch `SerializationException`. Return null, and use `mapNotNull`.
why: Unknown and broken are different cases. An unknown type is normal when the server is newer. A known type without an id is a server bug, and worth logging in a real app.
:::

:::quiz Next month the server adds a field `priority` to each note. Which apps in the store break?
* Those that did not set `ignoreUnknownKeys` | Right. The default is strict. It cannot be fixed from the server except by removing the field.
- None, because JSON ignores what it cannot read | The format has no opinion. This parser is strict unless you tell it otherwise.
- All of them, until the users install an update | Apps with `ignoreUnknownKeys = true` simply skip the field.
:::

:::quiz Why not use the server's class directly in your UI?
- The compiler does not let UI code read it | It lets you. That is why it takes some discipline.
- It uses far more memory than a normal class | It is a normal class.
* Every server change would reach your screens | Right. A mapping function at the border stops the change in one place.
:::
