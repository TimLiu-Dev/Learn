title: Permissions and push messages
win: ask at the right moment and open the right screen from a notification.
minutes: 30
read: Request runtime permissions | https://developer.android.com/training/permissions/requesting
also: [Asking permission to use notifications](https://developer.apple.com/documentation/usernotifications/asking-permission-to-use-notifications)
also: [Firebase Cloud Messaging](https://firebase.google.com/docs/cloud-messaging)
---
Share the **decision**, not the dialog. "May we remind the user, and is now a good time?" is a rule. The window that asks belongs to the system.

## The two systems differ

| | Android | iOS |
|---|---|---|
| Notifications | must ask, from Android 13 | must always ask |
| After one "no" | may ask once more, then it is silent | **never again**, only in Settings |
| Why text | optional, in your own UI | required in `Info.plist` for camera, location and so on |
| Missing text | | camera, microphone, photos: the app is closed at once. Location: no dialog appears |

You get one chance on iOS. So never ask at the first start. Ask when the user does something that needs it, such as tapping "Remind me", and say why in your own words first.

```kotlin commonMain
enum class Permission { GRANTED, CAN_ASK, BLOCKED }

interface NotificationPermission {
    suspend fun status(): Permission
    suspend fun request(): Permission
}
```

`BLOCKED` is the state people forget. The system will not show a dialog, so a button that calls `request()` seems dead. Show a link to Settings instead.

## Push from end to end

1. Each app gets a **token** from Apple (APNs) or Google (FCM) and sends it to your server.
2. Tokens change. Send the new one whenever the system gives you one, and remove it at sign-out, or the next user of the phone gets private messages.
3. The server sends a message with an **id**, not the content. Lock screens are public.
4. A tap opens the app with that id. Shared code turns it into a back stack, using the same function as for [deep links](L12).

```kotlin
fun onNotificationTapped(data: Map<String, String>): List<Route> =
    backStackFor(data["link"].orEmpty())
```

Delivery is not guaranteed on either system, and silent messages are delayed or dropped to save battery. So a push means "there may be something new, go and sync". It is never the only copy of the data.

:::gaps react to each permission state
```kotlin
when (permission.status()) {
    Permission.GRANTED -> reminders.schedule(note)
    Permission.[[CAN_ASK]] -> showExplanation(onContinue = { scope.launch { permission.[[request]]() } })
    Permission.[[BLOCKED]] -> showLinkToSettings()
}
```
hint: In one state, a system dialog can still appear. In the other, it cannot.
hint: Explain first. The system dialog comes after the user agrees.
why: If the user says no to **your** explanation, the system dialog is never shown, and you can ask again another day.
:::

:::quiz When should an iPhone app ask to send notifications?
- At first start, while people still pay attention | They do not know the app yet, and most say no. That answer is final.
* When the user turns on something that needs it | Right. The reason is obvious at that moment.
- After a week, whatever the user is doing then | A random interruption gets a random answer.
:::

:::quiz A push says "Invoice 4711: overdue, 2,300 euros". What is wrong with it?
* It shows private data on a locked screen | Right. Send an id and a neutral text, and load the details after unlocking.
- It is longer than the text that is allowed | The limits are about 4 KB. Length is not the problem.
- It must be sent as a silent message instead | Silent messages show nothing and may be dropped.
:::

:::steps Do it now
- Add a "Remind me tomorrow" button to FieldNotes with a local notification, on Android first.
- Say no in the dialog, then make the blocked state helpful.
:::
