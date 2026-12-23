title: Live updates that reconnect
win: keep a WebSocket feed correct through tunnels, lifts and server restarts.
minutes: 45
read: WebSockets in Ktor client | https://ktor.io/docs/client-websockets.html
also: [Kotlin flows](https://kotlinlang.org/docs/coroutines-flow.html)
also: [WebSockets on iOS](../../IOS/lessons/0023-streaming-websockets-background-urlsession.html) in your iOS course
---
A WebSocket is one connection that stays open, so the server can speak first. Opening it takes a minute to learn. Keeping the data **correct** when it breaks is the real work.

## A connection is a flow

Collecting opens it, cancelling closes it, and an error ends it:

:::file 3-senior-pulsesync/core/realtime/src/commonMain/kotlin/dev/pulse/realtime/WebSocketTransport.kt | override fun connect() | }

This function does not reconnect. That is on purpose. One piece opens a connection, and another decides what to do when it ends. You can then test the second one without a network.

## Three ways to lose data

1. **You miss events while disconnected.** Tell the server the last event id you have, and it sends what came after. If it cannot, fetch the full list again on every reconnect.
2. **You get events twice.** After a reconnect the server may repeat some. Ignore ids you have already seen.
3. **The connection is dead, but nobody told you.** A phone that moves from Wi-Fi to mobile data can hold a socket that never fails and never speaks. Agree on a heartbeat, and treat silence as a lost connection.

## Wait before you reconnect

Reconnecting in a tight loop empties the battery and attacks your own server. Wait 1 s, 2 s, 4 s and so on up to 30 s. Go back to 1 s only when a connection has **really delivered something**. If you reset as soon as it opens, a server that accepts and then drops you creates the tight loop again.

:::warn Phones close sockets in the background
iOS suspends your app soon after the user leaves it. Do not fight this. Close the feed when the app goes to the background, reconnect when it returns, and use push for anything that cannot wait.
:::

:::drill Wrap any connection in a flow that reconnects, resumes where it stopped and never repeats an event.
hint: `flow { while (true) { connect(lastId).catch { }.collect { ... }; delay(wait) } }`. `catch { }` handles only failures of the connection. A `try` around `collect` would also swallow failures of your own collector.
hint: Keep `lastId` and the number of failures outside the loop. Set failures to zero when an event arrives.
hint: Skip an event when its id is not greater than `lastId`.
why: `delay` and `collect` both stop when the collector is cancelled, so leaving the screen ends the loop. There is no flag to maintain.
:::

:::quiz When should the waiting time go back to one second?
- As soon as the new connection has been opened | A server that accepts and then drops you would put you in a fast loop.
* Once the new connection has delivered an event | Right. A delivered event proves that the connection really works.
- After ten minutes, whatever has happened since | Time says nothing about whether the server has recovered.
:::

:::quiz The socket is open and silent for five minutes. Is the feed up to date?
- Yes, because an open socket always gets events | A half-dead socket reports no error at all.
- No, since sockets close by themselves when idle | Some networks do that, but often without telling the phone.
* Unknown, unless the server sends a heartbeat | Right. With an agreed heartbeat, silence becomes information.
:::
