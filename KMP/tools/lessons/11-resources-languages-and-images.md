title: Text, languages and images
win: ship shared strings in two languages and load images without wasting memory.
minutes: 25
read: Compose Multiplatform resources | https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources.html
also: [Localising strings](https://kotlinlang.org/docs/multiplatform/compose-localize-strings.html)
also: [Coil: getting started](https://coil-kt.github.io/coil/getting_started/)
---
Android's `R.string` does not exist in `commonMain`. Compose Multiplatform has its own version, and it will look familiar.

## Files

```text
shared/src/commonMain/composeResources/
├── values/strings.xml       the default language
├── values-es/strings.xml    Spanish
├── drawable/                images and vector drawables
└── font/
```

The build generates a `Res` object, so a misspelled name is a compile error:

```kotlin
Text(stringResource(Res.string.new_habit))
```

## Never build sentences from pieces

`"$count days"` is wrong for 1 in English. In Polish it needs three forms, and in Arabic six. Use a plural and let the language decide:

```xml values/strings.xml
<plurals name="streak">
    <item quantity="one">%1$d day streak</item>
    <item quantity="other">%1$d days streak</item>
</plurals>
```

```kotlin
pluralStringResource(Res.plurals.streak, row.streak, row.streak)
```

The number appears twice for a reason. The first chooses the form, the second is printed.

Keep whole sentences together. `stringResource(a) + name + stringResource(b)` cannot be translated into a language with another word order. Use one string with `%1$s`.

:::warn iOS needs to know your languages
Xcode only offers a language that the app declares. Add each one under *Project > Info > Localizations*. The projects here list `en` and `es`.
:::

## Images from the network

Coil is the usual choice, and it is multiplatform. Add `coil-compose` and `coil-network-ktor3` to `commonMain`, in version **3.6.0**. The newer 3.7.0 is built with Kotlin 2.5, so our Kotlin 2.4 cannot use it for iPhone ([lesson 2](L2) explains why). It also needs a Ktor engine on each platform, which FieldNotes has and Tally does not ([lesson 16](L16)).

```kotlin
AsyncImage(
    model = note.photoUrl,
    contentDescription = note.title,
    modifier = Modifier.size(96.dp),
    contentScale = ContentScale.Crop,
)
```

The `size` is doing important work. A photo of 4000 by 3000 pixels takes about 48 MB once decoded, at four bytes per pixel. When Coil knows the target is 96 dp, it decodes a small version. A list of photos without a size is a common reason for iOS to close an app.

:::gaps a plural with a number in it
```kotlin
Text(
    [[pluralStringResource]](
        Res.[[plurals]].photo_count,
        photos.size,   // chooses the form
        [[photos.size]],   // fills %1$d
    )
)
```
hint: It is `stringResource` for one form. This one has several.
hint: The same number is needed twice, for two different jobs.
why: The quantity picks "one" or "other" by the rules of the user's language. The format argument prints it.
:::

:::quiz Why is `"${count} " + stringResource(Res.string.days)` a bug even with a translated word?
- Joining strings is slow inside a composable | The cost is tiny. The result is wrong in many languages.
* Word order and plural forms differ by language | Right. Some languages have three or more plural forms, and some put the number last.
- `stringResource` cannot be used next to text | It returns a normal String, so it can. It just should not be.
:::

:::quiz A list of phone photos makes the iPhone app close. What do you check first?
- Whether the pictures are stored as PNG files | The file format changes the download. In memory, both cost the same.
- Whether the list is inside a `LazyColumn` | Worth having, but a dozen full-size photos on screen are already too much.
* Whether each image is decoded at display size | Right. Full-size decoding costs tens of megabytes per photo.
:::

:::steps Do it now
- Switch your phone to Spanish and open Tally.
- Add one string in both languages and use it. Then delete the Spanish one and see which language is shown.
:::
