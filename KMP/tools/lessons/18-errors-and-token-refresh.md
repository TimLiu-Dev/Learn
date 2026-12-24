title: Failures, retries and token refresh
win: handle every way a request can fail and refresh a login once, not ten times.
minutes: 50
read: Bearer authentication in Ktor client | https://ktor.io/docs/client-bearer-auth.html
also: [Retrying failed requests](https://ktor.io/docs/client-request-retry.html)
also: [Exponential backoff and jitter](https://aws.amazon.com/builders-library/timeouts-retries-and-backoff-with-jitter/) from the Amazon Builders' Library
---
Phones lose their connection all day. A mid-level engineer is trusted because their code has an answer for each kind of failure.

## Each failure needs its own reaction

| What happened | What it means | What to do |
|---|---|---|
| no connection, timeout | nobody knows if the server got it | try again later |
| 5xx | the server is in trouble | try again later, slowly |
| 401 | the login is no longer valid | refresh, then sign out if that fails |
| 429 | you ask too often | wait as long as `Retry-After` says, then try again |
| other 4xx | the request itself is wrong | never send it again unchanged, tell someone |

A 409 is special too: it means somebody was faster, and [lesson 22](L22) deals with it.

Turn the outcomes into a type, so that the compiler reminds callers to handle each one. To keep it small, FieldNotes treats 429 like any other 4xx:

:::file 2-mid-fieldnotes/shared/src/commonMain/kotlin/dev/fieldnotes/remote/Remote.kt | sealed interface ApiResult | }

## Retry only what is safe to repeat

A timeout does not mean the server did nothing. Repeating `GET` is harmless. Repeating "create payment" may charge twice. Make writes repeatable: send an id that **the phone** created, so the server recognises the second attempt. FieldNotes does this with note ids.

Wait longer after each failure (1 s, 2 s, 4 s) and add some randomness. Otherwise every phone in the country retries in the same second when your server comes back.

## Refreshing a token

An access token lives for minutes. A refresh token gets new ones. Ktor's `Auth` plugin attaches the first and, on a 401, runs your refresh block and repeats the request:

:::file 2-mid-fieldnotes/shared/src/solutions/kotlin/dev/fieldnotes/remote/M1KtorNotesRemote.kt | install(Auth) { | else -> throw IOException

There are four traps in those few lines:

- **Ten requests, ten refreshes.** The plugin lets one refresh run and the others wait. If you write your own, you need a `Mutex` for that.
- **No connection while refreshing.** This must not sign the user out. Only the server saying 401 may do that.
- **The user leaves during the refresh.** Many servers replace the refresh token each time. If the request is cancelled before you save the new one, the old one no longer works. `nonCancellableRefresh` prevents that.
- **Tokens are cached in memory.** After sign-out or a new login, call `client.clearAuthTokens()`, or the next user sends the previous user's token.

:::drill Build the client with one refresh for many requests, and translate every outcome into a type.
hint: `loadTokens` reads the store. `refreshTokens` has `oldTokens`, whose `refreshToken` you pass on.
hint: When `refresh` returns null, write null to the store and return null from the block.
hint: In `apiCall`, catch `IOException` only. Then `CancellationException` passes through without extra code.
why: Catching the narrow type is what keeps cancellation working. The statuses are checked before `read`, so a 404 page is never parsed as a note.
:::

:::quiz The network drops while the app is refreshing its token. What should happen?
- Sign out, since the refresh did not succeed | A tunnel would sign out every train passenger. The session may be perfectly fine.
* Keep the tokens, and report being offline | Right. Only a 401 from the refresh call proves the session is over.
- Repeat the refresh in a loop until it works | It drains the battery, and hides from the user that they are offline.
:::

:::quiz "Create order" timed out. When is an automatic retry safe?
* When the request carries an id made on the phone | Right. The server can see it already has that order. This is called idempotency.
- When the retry waits for two seconds or longer | Waiting does not tell you if the first one arrived.
- When the timeout is set to a very small value | A short timeout makes the uncertain case more common.
:::
