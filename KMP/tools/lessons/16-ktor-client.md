title: Talk to a server with Ktor
win: write an API class that both phones share and that you can test without a server.
minutes: 40
read: Ktor client: getting started | https://ktor.io/docs/client-create-new-application.html
also: [Client engines](https://ktor.io/docs/client-engines.html)
also: [Timeouts](https://ktor.io/docs/client-timeout.html)
also: [Data and sync sheet](R:data)
---
Retrofit needs the JVM. Ktor's client runs on every target, so it is the usual choice in shared code. You write requests as function calls instead of annotations.

## One client, two engines

`HttpClient` holds the settings. The *engine* opens the connections: OkHttp on Android, Darwin (Apple's `URLSession`) on iOS. Pass the engine in and your code never mentions a platform:

```kotlin
fun notesClient(engine: HttpClientEngine) = HttpClient(engine) {
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    install(HttpTimeout) { requestTimeoutMillis = 20_000 }
}
```

Create **one** client and keep it. It owns a connection pool and threads. A new client per request is a slow leak.

:::warn Set a timeout yourself
Ktor adds none of its own. What happens to a server that never answers then depends on the engine, so it differs between your two phones.
:::

## Status codes do not throw

Coming from Retrofit, this surprises people. A 404 is a normal response. If you call `body<Note>()` on it, you get a confusing parsing error instead. Look at `status` first. [Lesson 18](L18) builds one place that does this for every request.

## Pages

A server never sends 10,000 notes at once. With *cursor* paging it sends some notes and a token that means "continue here":

```json
{ "notes": [ ... ], "nextCursor": "b2Zmc2V0" }
```

You send the cursor back unchanged and stop when it is null. Page numbers look simpler, but if a note is added while you load page 1, page 2 repeats one. A cursor does not have that problem.

## Test without a server

`MockEngine` answers instead of the network. Your real code, JSON and headers all run:

```kotlin
val engine = MockEngine { request ->
    assertEquals("/v1/notes", request.url.encodedPath)
    respond("""{"notes":[]}""", headers = headersOf("Content-Type", "application/json"))
}
```

:::drill Load every page of notes, with the cursor sent only when there is one.
hint: `client.get("$baseUrl/v1/notes") { parameter("limit", 50) }.body<NotePage>()`
hint: Call `parameter("cursor", cursor)` only when the cursor is not null.
hint: In `loadAll`, keep a cursor variable and loop with `do { } while (cursor != null)`.
why: The page call knows HTTP and the loop knows paging. Keeping them apart lets a screen load page by page later without new network code.
:::

:::quiz The server answers 404. What does `client.get(url)` do with the default settings?
- It throws an exception that you need to catch | Only if you set `expectSuccess = true`.
* It returns a response whose status you must read | Right. Check the status before you ask for the body.
- It returns null, since the resource was missing | Ktor never returns null for a response.
:::

:::quiz Why does the engine come in as a parameter?
* Each platform and each test can supply its own | Right. OkHttp, Darwin or MockEngine, with the same shared code.
- An engine created in common code runs too slowly | Speed is the same. `HttpClient()` can even find an engine by itself.
- Ktor allows only a single engine in each process | You can create several. You just rarely need to.
:::
