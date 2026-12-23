window.KMP_QUESTIONS = [
{
"id": "1.1",
"lesson": 1,
"q": "Shared code needs the battery level, which only Android and iOS system APIs know. Which source sets in <code>shared</code> can hold that code?",
"o": [
[
"In <code>commonMain</code>, with an if check per system",
"Common code cannot even name <code>BatteryManager</code> or <code>UIDevice</code>. The compiler stops you before any check runs.",
false
],
[
"In <code>androidMain</code> and <code>iosMain</code>, one version each",
"Right. Each folder sees its own platform. Lesson 6 shows how common code calls them.",
true
],
[
"In <code>commonTest</code>, because it is compiled for both",
"That folder holds tests. App code cannot use it.",
false
]
]
},
{
"id": "1.2",
"lesson": 1,
"q": "A tutorial puts <code>com.android.application</code> and the multiplatform plugin in one module. What do you do in 2027?",
"o": [
[
"Copy it, since both plugins are still supported",
"Both plugins exist, but AGP 9 refuses the combination in one module.",
false
],
[
"Replace the plugin with <code>com.android.library</code>",
"That one is refused as well. The multiplatform module has its own Android library plugin.",
false
],
[
"Split it: a shared module plus an Android app",
"Right. The shared module uses <code>com.android.kotlin.multiplatform.library</code>, and the app depends on it.",
true
]
]
},
{
"id": "2.1",
"lesson": 2,
"q": "Gradle reports no matching variant for <code>ios_simulator_arm64</code> on a library in <code>commonMain</code>. What is the likely cause?",
"o": [
[
"The library has no version for that target",
"Right. Check klibs.io, then pick another library or put it behind an interface on Android only.",
true
],
[
"The Gradle cache is damaged and needs deleting",
"Deleting caches is slow and rarely helps. The message names a missing target, which is a fact about the library.",
false
],
[
"Xcode is missing the simulator for that device",
"Gradle resolves libraries without looking at your simulators at all.",
false
]
]
},
{
"id": "2.2",
"lesson": 2,
"q": "Kotlin 2.6 is released today. When should your team upgrade?",
"o": [
[
"Today, since older versions stop working fast",
"Kotlin supports previous versions for a while. Nothing breaks on release day.",
false
],
[
"Only when Android Studio asks you to upgrade",
"The IDE does not know which compiler plugins your build depends on.",
false
],
[
"Once every compiler plugin you use supports it",
"Right. Check SKIE first, then the requirements of KSP and Compose, and upgrade in a separate change.",
true
]
]
},
{
"id": "3.1",
"lesson": 3,
"q": "You changed Kotlin code and pressed Run in Xcode. Who compiles the Kotlin?",
"o": [
[
"Xcode, with a built-in Kotlin compiler",
"Xcode only knows Swift, Objective-C and C. It has no Kotlin compiler.",
false
],
[
"Gradle, started by a script build phase",
"Right. That is why a Kotlin mistake shows up inside Xcode's build log.",
true
],
[
"Android Studio, which must stay open for it",
"Android Studio is not involved. The script calls the Gradle wrapper directly.",
false
]
]
},
{
"id": "3.2",
"lesson": 3,
"q": "<code>embedAndSignAppleFrameworkForXcode</code> fails when you run it in a terminal. What does that tell you?",
"o": [
[
"The framework is broken and must be rebuilt",
"The task never got as far as building anything.",
false
],
[
"Your signing certificate has probably expired",
"Signing is not reached. The simulator does not need a certificate either.",
false
],
[
"Nothing is wrong, since only Xcode can run it",
"Right. It needs variables that Xcode sets. Use a compile task to check code from a terminal.",
true
]
]
},
{
"id": "4.1",
"lesson": 4,
"q": "A Kotlin function throws <code>IllegalStateException</code>. It has no <code>@Throws</code>. Swift calls it inside <code>do / catch</code>. What happens?",
"o": [
[
"The catch block receives it as an NSError",
"Only declared exceptions are turned into errors that Swift can catch.",
false
],
[
"The app terminates and catch is never run",
"Right. Return a result type for expected failures, and declare what you do throw.",
true
],
[
"The call returns nil and execution goes on",
"Nothing converts an exception into nil.",
false
]
]
},
{
"id": "4.2",
"lesson": 4,
"q": "Why does a SwiftUI view keep its counter in <code>@State</code> and not in a plain <code>var</code>?",
"o": [
[
"The view is a struct that is often recreated",
"Right. SwiftUI stores <code>@State</code> outside the struct, so the value survives.",
true
],
[
"Plain properties are not visible to <code>body</code>",
"<code>body</code> can read them. They just start again each time the view is made.",
false
],
[
"It makes the counter safe to use on threads",
"<code>@State</code> is about lifetime, not about threads.",
false
]
]
},
{
"id": "5.1",
"lesson": 5,
"q": "A team of two Kotlin developers builds a 40-screen internal tool for both phones. What fits best?",
"o": [
[
"Share the UI as well, with Compose on both",
"Right. Nobody is there to write 40 SwiftUI screens, and internal tools rarely need perfect iOS polish.",
true
],
[
"Share logic only, and write 40 screens twice",
"A good design with iOS developers. Here it doubles the work for a team that has none.",
false
],
[
"Share nothing, and write two separate apps",
"Every rule and bug fix would be done twice.",
false
]
]
},
{
"id": "5.2",
"lesson": 5,
"q": "Which piece is the strongest candidate for sharing?",
"o": [
[
"The way the Back gesture animates on screen",
"Users expect their own system's behaviour. A difference here is correct.",
false
],
[
"The rule that decides which edit wins in sync",
"Right. If the phones disagree about this, people lose data.",
true
],
[
"The code that asks for camera permission now",
"The system APIs and the wording differ per platform. Share the decision, not the dialog.",
false
]
]
},
{
"id": "6.1",
"lesson": 6,
"q": "You need secure token storage, and tests must run without a phone. Which do you choose?",
"o": [
[
"An interface with one class for each platform",
"Right. Tests pass an in-memory version, and the real ones use Keystore and Keychain.",
true
],
[
"An <code>expect class</code> with an <code>actual</code> per platform",
"It compiles, but tests get the real one, which needs a device. Expected classes are also Beta.",
false
],
[
"An <code>if</code> in common code that checks the platform",
"Common code cannot reference Keystore or Keychain in either branch.",
false
]
]
},
{
"id": "6.2",
"lesson": 6,
"q": "An SDK for iOS is written only in Swift. How can shared Kotlin use it?",
"o": [
[
"Import it in <code>iosMain</code> like any Apple framework",
"Kotlin's bindings read Objective-C and C headers. A Swift-only API has none.",
false
],
[
"Rewrite the SDK in Kotlin inside <code>iosMain</code>",
"Possible in theory, and a large job you would then maintain for ever.",
false
],
[
"Implement a Kotlin interface in Swift, pass it in",
"Right. Swift can conform to the exported interface, so the dependency points the right way.",
true
]
]
},
{
"id": "7.1",
"lesson": 7,
"q": "One of two <code>async</code> calls in a <code>coroutineScope</code> throws. What happens to the other?",
"o": [
[
"It finishes, and its result is still used later",
"Only with <code>supervisorScope</code>, or if the failure is caught inside the <code>async</code>.",
false
],
[
"It is cancelled, and the scope throws the error",
"Right. Children succeed or fail as a group unless you say otherwise.",
true
],
[
"It keeps running after the function has returned",
"That is exactly what structured concurrency prevents.",
false
]
]
},
{
"id": "7.2",
"lesson": 7,
"q": "Why is <code>runCatching { api.load() }</code> risky in a ViewModel?",
"o": [
[
"It is slower than a normal try and catch block",
"The cost is the same. The behaviour is the problem.",
false
],
[
"It only catches errors on the main dispatcher",
"It catches on any thread, and catches too much.",
false
],
[
"It swallows cancellation and treats it as an error",
"Right. The coroutine carries on after it should have stopped.",
true
]
]
},
{
"id": "8.1",
"lesson": 8,
"q": "A screen rotates at the exact moment a save finishes. Which design always shows the message?",
"o": [
[
"A <code>Channel</code> the screen collects as events",
"The event may be consumed by the old screen just as it goes away.",
false
],
[
"A <code>SharedFlow</code> with the default settings",
"With no replay and no collector, the value is simply dropped.",
false
],
[
"A field in the state, cleared once it is shown",
"Right. State is still there when the new screen starts reading.",
true
]
]
},
{
"id": "8.2",
"lesson": 8,
"q": "Why <code>WhileSubscribed(5_000)</code> and not <code>Eagerly</code>?",
"o": [
[
"It stops the work when nobody is watching",
"Right. The five seconds bridge a rotation, so the work does not restart.",
true
],
[
"It makes sure each value is delivered once",
"Sharing strategies control when to start and stop, not delivery.",
false
],
[
"It refreshes the data every five seconds",
"It is a delay before stopping, not a repeat interval.",
false
]
]
},
{
"id": "9.1",
"lesson": 9,
"q": "Apple redesigns the system switch in the next iOS. What happens to a Material <code>Switch</code> in your shared UI?",
"o": [
[
"It changes too, since iOS draws the control",
"iOS does not draw it. Skia does, from Compose's own code.",
false
],
[
"It looks the same until you change the code",
"Right. Compose draws it. To get the system control, embed the native one, as in lesson 31.",
true
],
[
"It stops working until you rebuild the app",
"The control does not depend on the system switch at all.",
false
]
]
},
{
"id": "9.2",
"lesson": 9,
"q": "Why should <code>HabitsScreen</code> receive state and not a ViewModel?",
"o": [
[
"A ViewModel cannot be used in <code>commonMain</code>",
"It can. Tally's lives there.",
false
],
[
"Composables recompose faster without classes",
"Speed is not the reason. A stable ViewModel parameter is fine for performance.",
false
],
[
"Previews and tests can show any state directly",
"Right. You can check \"loading\" or \"empty\" without building the whole app.",
true
]
]
},
{
"id": "10.1",
"lesson": 10,
"q": "Your layout checks <code>isTablet</code> to show two columns. When does that go wrong?",
"o": [
[
"When a tablet uses dark mode in the evening",
"Dark mode changes colours, not the space you have.",
false
],
[
"When the app gets a narrow half of the screen",
"Right. It is still a tablet, but there is no room for two columns. Measure the space.",
true
],
[
"When the phone has a very high pixel density",
"Sizes in dp already take density into account.",
false
]
]
},
{
"id": "10.2",
"lesson": 10,
"q": "A row shows a red dot when a sync failed. What is missing?",
"o": [
[
"A brighter red so that the dot is easy to see",
"Many people cannot tell red from green, however bright it is.",
false
],
[
"An animation so that people notice the change",
"Movement alone still says nothing to a screen reader.",
false
],
[
"Words that say it failed, for eyes and for ears",
"Right. Text helps colour-blind users, screen readers and everyone else.",
true
]
]
},
{
"id": "11.1",
"lesson": 11,
"q": "Why is <code>&quot;${count} &quot; + stringResource(Res.string.days)</code> a bug even with a translated word?",
"o": [
[
"Joining strings is slow inside a composable",
"The cost is tiny. The result is wrong in many languages.",
false
],
[
"Word order and plural forms differ by language",
"Right. Some languages have three or more plural forms, and some put the number last.",
true
],
[
"<code>stringResource</code> cannot be used next to text",
"It returns a normal String, so it can. It just should not be.",
false
]
]
},
{
"id": "11.2",
"lesson": 11,
"q": "A list of phone photos makes the iPhone app close. What do you check first?",
"o": [
[
"Whether the pictures are stored as PNG files",
"The file format changes the download. In memory, both cost the same.",
false
],
[
"Whether the list is inside a <code>LazyColumn</code>",
"Worth having, but a dozen full-size photos on screen are already too much.",
false
],
[
"Whether each image is decoded at display size",
"Right. Full-size decoding costs tens of megabytes per photo.",
true
]
]
},
{
"id": "12.1",
"lesson": 12,
"q": "A detail key holds the entire <code>Habit</code> object. What goes wrong first?",
"o": [
[
"It shows old data after the habit is edited",
"Right. The key is a saved copy. Pass the id and read the current habit.",
true
],
[
"It cannot be stored, since keys must be strings",
"Any serializable class can be a key.",
false
],
[
"It makes the transition animation much slower",
"The animation does not look inside the key.",
false
]
]
},
{
"id": "12.2",
"lesson": 12,
"q": "The app opens from a link to a note. What should the back stack hold?",
"o": [
[
"Only the note, as that is what they asked for",
"Back would leave the app at once, which feels broken.",
false
],
[
"The previous stack, with the note put on top",
"Back would lead to a screen from another task that they had forgotten.",
false
],
[
"The list first, and then the note on top of it",
"Right. Back leads to a sensible parent, as if they had walked there.",
true
]
]
},
{
"id": "13.1",
"lesson": 13,
"q": "Two screens each create a DataStore for the same file. What happens?",
"o": [
[
"They share the file, and the last write wins",
"DataStore guards against this, because silent loss is worse than a crash.",
false
],
[
"It throws, since one file allows one instance",
"Right. Create it once and pass it to whoever needs it.",
true
],
[
"Each gets a private copy until the app closes",
"There is no copy. Both would point at the same file.",
false
]
]
},
{
"id": "13.2",
"lesson": 13,
"q": "Where should a login token be stored?",
"o": [
[
"In DataStore, since the app folder is private",
"Private is not encrypted. Backups and rooted phones can expose it.",
false
],
[
"In a constant, since the source is compiled",
"Anyone can read strings out of an app. It also cannot change per user.",
false
],
[
"In encrypted storage backed by the system",
"Right. Keystore and Keychain exist for this. Lesson 23 builds both.",
true
]
]
},
{
"id": "14.1",
"lesson": 14,
"q": "Coverage is 95%, yet a wrong limit reached users. How is that possible?",
"o": [
[
"The line ran in a test, but nothing checked it",
"Right. Coverage counts execution. Only an assertion can notice a wrong result.",
true
],
[
"The bug must be in the 5% that is not covered",
"Perhaps, but a covered line with a weak assertion hides bugs just as well.",
false
],
[
"Coverage tools do not work on shared modules",
"They do, for example Kover on the JVM target.",
false
]
]
},
{
"id": "14.2",
"lesson": 14,
"q": "A test passes on the JVM and fails on the iPhone simulator. What does that mean?",
"o": [
[
"The simulator is unreliable, so run it again",
"It may be flaky, but do not start there. Differences between targets are real.",
false
],
[
"Shared tests are only meant to run on the JVM",
"Running on every target is the whole point of <code>commonTest</code>.",
false
],
[
"The two targets differ, and users would see it",
"Right. Dates, regular expressions and number formats are the usual suspects.",
true
]
]
},
{
"id": "15.1",
"lesson": 15,
"q": "You have been stuck on milestone 3 for an hour. What helps most?",
"o": [
[
"Open the solution and type it out line by line",
"It feels productive, and you will not be able to do it alone tomorrow.",
false
],
[
"Write down what you expected and what happened",
"Right. Half the time this shows the bug. If not, it is the question to ask your teacher.",
true
],
[
"Skip it and do the screen in milestone 4 now",
"The screen needs the state, so you would be stuck twice.",
false
]
]
},
{
"id": "15.2",
"lesson": 15,
"q": "Your app works on Android and crashes at start on the iPhone. What do you look at first?",
"o": [
[
"The Xcode console, for the exception message",
"Right. Kotlin prints the exception and its stack there. Read it before you change anything.",
true
],
[
"The shared code, for anything that looks wrong",
"Guessing in the whole code base is slow. The crash already names the place.",
false
],
[
"The Gradle files, by updating all the versions",
"This changes many things at once, and you still do not know the cause.",
false
]
]
},
{
"id": "16.1",
"lesson": 16,
"q": "The server answers 404. What does <code>client.get(url)</code> do with the default settings?",
"o": [
[
"It throws an exception that you need to catch",
"Only if you set <code>expectSuccess = true</code>.",
false
],
[
"It returns a response whose status you must read",
"Right. Check the status before you ask for the body.",
true
],
[
"It returns null, since the resource was missing",
"Ktor never returns null for a response.",
false
]
]
},
{
"id": "16.2",
"lesson": 16,
"q": "Why does the engine come in as a parameter?",
"o": [
[
"Each platform and each test can supply its own",
"Right. OkHttp, Darwin or MockEngine, with the same shared code.",
true
],
[
"An engine created in common code runs too slowly",
"Speed is the same. <code>HttpClient()</code> can even find an engine by itself.",
false
],
[
"Ktor allows only a single engine in each process",
"You can create several. You just rarely need to.",
false
]
]
},
{
"id": "17.1",
"lesson": 17,
"q": "Next month the server adds a field <code>priority</code> to each note. Which apps in the store break?",
"o": [
[
"Those that did not set <code>ignoreUnknownKeys</code>",
"Right. The default is strict. It cannot be fixed from the server except by removing the field.",
true
],
[
"None, because JSON ignores what it cannot read",
"The format has no opinion. This parser is strict unless you tell it otherwise.",
false
],
[
"All of them, until the users install an update",
"Apps with <code>ignoreUnknownKeys = true</code> simply skip the field.",
false
]
]
},
{
"id": "17.2",
"lesson": 17,
"q": "Why not use the server's class directly in your UI?",
"o": [
[
"The compiler does not let UI code read it",
"It lets you. That is why it takes some discipline.",
false
],
[
"It uses far more memory than a normal class",
"It is a normal class.",
false
],
[
"Every server change would reach your screens",
"Right. A mapping function at the border stops the change in one place.",
true
]
]
},
{
"id": "18.1",
"lesson": 18,
"q": "The network drops while the app is refreshing its token. What should happen?",
"o": [
[
"Sign out, since the refresh did not succeed",
"A tunnel would sign out every train passenger. The session may be perfectly fine.",
false
],
[
"Keep the tokens, and report being offline",
"Right. Only a 401 from the refresh call proves the session is over.",
true
],
[
"Repeat the refresh in a loop until it works",
"It drains the battery, and hides from the user that they are offline.",
false
]
]
},
{
"id": "18.2",
"lesson": 18,
"q": "\"Create order\" timed out. When is an automatic retry safe?",
"o": [
[
"When the request carries an id made on the phone",
"Right. The server can see it already has that order. This is called idempotency.",
true
],
[
"When the retry waits for two seconds or longer",
"Waiting does not tell you if the first one arrived.",
false
],
[
"When the timeout is set to a very small value",
"A short timeout makes the uncertain case more common.",
false
]
]
},
{
"id": "19.1",
"lesson": 19,
"q": "When should the waiting time go back to one second?",
"o": [
[
"As soon as the new connection has been opened",
"A server that accepts and then drops you would put you in a fast loop.",
false
],
[
"Once the new connection has delivered an event",
"Right. A delivered event proves that the connection really works.",
true
],
[
"After ten minutes, whatever has happened since",
"Time says nothing about whether the server has recovered.",
false
]
]
},
{
"id": "19.2",
"lesson": 19,
"q": "The socket is open and silent for five minutes. Is the feed up to date?",
"o": [
[
"Yes, because an open socket always gets events",
"A half-dead socket reports no error at all.",
false
],
[
"No, since sockets close by themselves when idle",
"Some networks do that, but often without telling the phone.",
false
],
[
"Unknown, unless the server sends a heartbeat",
"Right. With an agreed heartbeat, silence becomes information.",
true
]
]
},
{
"id": "20.1",
"lesson": 20,
"q": "Saving a note with <code>REPLACE</code> makes its photos disappear. Why?",
"o": [
[
"REPLACE deletes the row, and photos cascade",
"Right. The foreign key does its job when the old row goes. Use <code>@Upsert</code>.",
true
],
[
"The photo table was never added to the database",
"Then the app would not compile or start.",
false
],
[
"Room clears related tables on every new write",
"Room never does that. SQLite followed the cascade rule you wrote.",
false
]
]
},
{
"id": "20.2",
"lesson": 20,
"q": "Why use the bundled SQLite driver on both phones?",
"o": [
[
"It is the only driver that runs on an iPhone",
"iOS also has a driver that uses the system's SQLite.",
false
],
[
"It encrypts the database file without any code",
"It does not encrypt. That needs another library.",
false
],
[
"Both apps then have the same SQLite version",
"Right. A query you tested behaves the same on every phone.",
true
]
]
},
{
"id": "21.1",
"lesson": 21,
"q": "You shipped version 2 with a mistake in its migration. What do you do?",
"o": [
[
"Correct that migration and release it once more",
"Phones already on version 2 will never run it again.",
false
],
[
"Leave it, and repair the data in version 3",
"Right. Every phone, broken or not, passes through the next step.",
true
],
[
"Lower the version number, so it will run again",
"Room refuses to open a file that is newer than the code.",
false
]
]
},
{
"id": "21.2",
"lesson": 21,
"q": "Which test gives real confidence in a migration?",
"o": [
[
"One that creates version 2 and writes to it",
"It never runs the migration.",
false
],
[
"One that runs the SQL on a table with no rows",
"Most migrations work on an empty table.",
false
],
[
"One that opens an old file with rows inside",
"Right. It is what happens on a user's phone.",
true
]
]
},
{
"id": "22.1",
"lesson": 22,
"q": "Why keep the original version (<code>base</code>) and not only yours and theirs?",
"o": [
[
"Without it you cannot tell who changed what",
"Right. \"Pump\" and \"Pump 7\" differ, but only the base shows which one is the edit.",
true
],
[
"The server asks for it with every single request",
"The server only needs the version number.",
false
],
[
"It lets the user undo any change they have made",
"A nice side effect at most. Merging is the reason.",
false
]
]
},
{
"id": "22.2",
"lesson": 22,
"q": "A user deletes a note offline. Why keep the row, marked as deleted?",
"o": [
[
"Removing rows from SQLite is slow on a phone",
"It is fast. The problem is forgetting, not speed.",
false
],
[
"The server must be told, or it will come back",
"Right. The mark is the reminder. Remove the row once the server confirms.",
true
],
[
"Room does not allow deletes while it is offline",
"Room knows nothing about your connection.",
false
]
]
},
{
"id": "23.1",
"lesson": 23,
"q": "What does the Android Keystore actually keep for you?",
"o": [
[
"The login token itself, in an encrypted form",
"You encrypt and store the token. Keystore only has the key.",
false
],
[
"A key that your app can use but cannot read",
"Right. On most phones it is held in secure hardware.",
true
],
[
"A copy of your release signing certificate",
"That is a different thing with a similar name.",
false
]
]
},
{
"id": "23.2",
"lesson": 23,
"q": "Background sync on iOS fails only at night. What is a likely reason?",
"o": [
[
"The token is readable only while unlocked",
"Right. The phone is locked at night. <code>AfterFirstUnlock</code> solves it.",
true
],
[
"The Keychain is cleared by iOS every evening",
"iOS never does that.",
false
],
[
"Tokens always expire at midnight, server time",
"They might, but then a refresh would fix it. Reading the token is what fails here.",
false
]
]
},
{
"id": "24.1",
"lesson": 24,
"q": "A product manager wants iOS to upload every 15 minutes. What do you answer?",
"o": [
[
"Fine, I will set the interval to 15 minutes",
"There is no interval on iOS. <code>earliestBeginDate</code> is only a lower limit.",
false
],
[
"Impossible, as iOS allows no background work",
"It allows some. It just does not promise when.",
false
],
[
"iOS decides when. We sync on open and on edit",
"Right. Say what you can promise, and design so that it is enough.",
true
]
]
},
{
"id": "24.2",
"lesson": 24,
"q": "Why must <code>sync()</code> be safe to run twice in a row?",
"o": [
[
"Both systems may stop it and start it again",
"Right. Work can end halfway at any moment. Starting again must not send anything twice.",
true
],
[
"Android always runs each worker exactly twice",
"It does not, but it may run one again after a stop.",
false
],
[
"Two threads are needed to upload quickly enough",
"Speed is not the point. FieldNotes even allows only one at a time.",
false
]
]
},
{
"id": "25.1",
"lesson": 25,
"q": "A colleague forgets one line in a Koin module. The project does not use the compiler plugin. When do you find out?",
"o": [
[
"At once, because the module does not compile",
"True for Metro and kotlin-inject, and for Koin with its compiler plugin. Not for plain Koin.",
false
],
[
"When a test or a user first needs the object",
"Right. So make sure it is a test.",
true
],
[
"Never, since Koin creates an empty object",
"Koin throws an error that names the missing type.",
false
]
]
},
{
"id": "25.2",
"lesson": 25,
"q": "Which class should know that your app uses Koin?",
"o": [
[
"Only the code that starts and wires the app",
"Right. Everything else just has constructor parameters.",
true
],
[
"Every repository, so it can find its own parts",
"Then no repository can be tested or reused without Koin.",
false
],
[
"The domain layer, since it sits in the centre",
"The centre should know the least about libraries.",
false
]
]
},
{
"id": "26.1",
"lesson": 26,
"q": "After <code>advanceTimeBy(300)</code>, a task delayed by 300 ms has not run. Why?",
"o": [
[
"Virtual time is less exact than real time",
"It is exact. That is what makes it useful.",
false
],
[
"Tasks due at exactly that moment are left out",
"Right. Follow with <code>runCurrent()</code>, or advance by 301.",
true
],
[
"The dispatcher needs a real delay to wake up",
"No real time is involved.",
false
]
]
},
{
"id": "26.2",
"lesson": 26,
"q": "Turbine fails with \"Unconsumed events found\". What does it tell you?",
"o": [
[
"The flow emitted something you did not expect",
"Right. Decide whether the test missed a step or the code emits too much.",
true
],
[
"The test ran too slowly on the build machine",
"Virtual time does not depend on the machine.",
false
],
[
"The flow must be closed by hand in every test",
"<code>cancelAndIgnoreRemainingEvents()</code> exists, but it hides the question.",
false
]
]
},
{
"id": "27.1",
"lesson": 27,
"q": "You merge two repository calls into one. The app works, but 14 tests fail. What does this say?",
"o": [
[
"The refactoring has broken something important",
"If behaviour is unchanged, it has not.",
false
],
[
"The tests check calls when they should check results",
"Right. With fakes, a change like this breaks nothing.",
true
],
[
"There are too few tests around the repository",
"There are plenty. They look at the wrong thing.",
false
]
]
},
{
"id": "27.2",
"lesson": 27,
"q": "Where do you put the fake when you test <code>NotesApi</code>?",
"o": [
[
"In place of <code>NotesApi</code>, returning ready notes",
"Then the test runs none of the code it is meant to check.",
false
],
[
"In front of a real test server on the internet",
"Slow, and it fails when the server or your network does.",
false
],
[
"In the engine, so the rest of the code is real",
"Right. Only the outside world is replaced.",
true
]
]
},
{
"id": "28.1",
"lesson": 28,
"q": "A test cannot find your icon button by any label. What is the best fix?",
"o": [
[
"Add a test tag, so that the test can find it",
"The test passes, and the button is still silent for a screen reader.",
false
],
[
"Add a content description that says what it does",
"Right. It fixes the test and the accessibility problem together.",
true
],
[
"Find it by its position on the screen instead",
"Any change to the layout breaks the test.",
false
]
]
},
{
"id": "28.2",
"lesson": 28,
"q": "Which bug can only a test on a real phone or simulator catch?",
"o": [
[
"The Add button stays enabled on an empty field",
"A fast screen test sees that.",
false
],
[
"The streak is off by one after a missed day",
"A unit test finds this in a millisecond.",
false
],
[
"The keyboard covers the field you are typing in",
"Right. The keyboard belongs to the system, so the system must be there.",
true
]
]
},
{
"id": "29.1",
"lesson": 29,
"q": "You add a third subtype to a sealed class. With the plain framework, what does Swift do?",
"o": [
[
"It fails to compile until the case is handled",
"That is what you get with SKIE or Swift export.",
false
],
[
"It compiles, and the new case hits <code>default</code>",
"Right. Nobody is warned. It is the strongest argument for better interop.",
true
],
[
"It crashes as soon as the framework is loaded",
"Loading is fine. The new case is just treated as \"something else\".",
false
]
]
},
{
"id": "29.2",
"lesson": 29,
"q": "Your team ships next month. Which interop do you choose in early 2027?",
"o": [
[
"SKIE or a small callback API you control",
"Right. Both are proven. The callback API has no tie to the Kotlin version.",
true
],
[
"Swift export, because it will be the standard",
"Perhaps it will. While it is Beta, details may change and limitations remain.",
false
],
[
"Rewrite the shared code in Swift just for iOS",
"That gives up the reason for sharing at all.",
false
]
]
},
{
"id": "30.1",
"lesson": 30,
"q": "The list flickers and loses its scroll position at every update. What is the likely cause?",
"o": [
[
"SwiftUI cannot show data that comes from Kotlin",
"It can. It only sees Swift-visible objects.",
false
],
[
"The updates arrive on the wrong dispatcher here",
"That gives a crash or a runtime warning, not jumping rows.",
false
],
[
"Rows have no stable id, so all of them look new",
"Right. Use the incident's own id, not the index or a new UUID.",
true
]
]
},
{
"id": "30.2",
"lesson": 30,
"q": "Why keep Kotlin types out of most SwiftUI views?",
"o": [
[
"One file changes when the shared API changes",
"Right. It also lets iOS developers preview views with simple data.",
true
],
[
"SwiftUI views run faster with Swift-only types",
"There is a small cost to crossing the border, but design is the main reason.",
false
],
[
"Apple rejects apps whose views use other types",
"Apple does not care which language made a class.",
false
]
]
},
{
"id": "31.1",
"lesson": 31,
"q": "A click listener is added in <code>update</code>. What do users notice?",
"o": [
[
"Nothing, because <code>update</code> runs a single time",
"<code>factory</code> runs once. <code>update</code> runs again after changes.",
false
],
[
"One tap starts the action several times",
"Right. Each update adds another listener. Add it in <code>factory</code>.",
true
],
[
"The view disappears after its second update",
"The view stays. The listeners pile up.",
false
]
]
},
{
"id": "31.2",
"lesson": 31,
"q": "You add one shared screen to a large iOS app. Who should own the navigation?",
"o": [
[
"The iOS app, which pushes the screen itself",
"Right. One owner means that Back, titles and gestures stay consistent.",
true
],
[
"The Compose screen, with its own back stack",
"Then the swipe back leaves the whole feature, not one step.",
false
],
[
"Both, and they inform each other of changes",
"Keeping two stacks in step is a steady source of bugs.",
false
]
]
},
{
"id": "32.1",
"lesson": 32,
"q": "When should an iPhone app ask to send notifications?",
"o": [
[
"At first start, while people still pay attention",
"They do not know the app yet, and most say no. That answer is final.",
false
],
[
"When the user turns on something that needs it",
"Right. The reason is obvious at that moment.",
true
],
[
"After a week, whatever the user is doing then",
"A random interruption gets a random answer.",
false
]
]
},
{
"id": "32.2",
"lesson": 32,
"q": "A push says \"Invoice 4711: overdue, 2,300 euros\". What is wrong with it?",
"o": [
[
"It shows private data on a locked screen",
"Right. Send an id and a neutral text, and load the details after unlocking.",
true
],
[
"It is longer than the text that is allowed",
"The limits are about 4 KB. Length is not the problem.",
false
],
[
"It must be sent as a silent message instead",
"Silent messages show nothing and may be dropped.",
false
]
]
},
{
"id": "33.1",
"lesson": 33,
"q": "Why not run everything on macOS and keep one simple job?",
"o": [
[
"Gradle builds for Android do not work on macOS",
"They work well there. You do it every day.",
false
],
[
"It costs more, and mistakes are reported later",
"Right. The quick Linux job gives an answer while the Mac is still starting.",
true
],
[
"GitHub allows only one macOS job for each project",
"There are limits on parallel jobs, but not that one.",
false
]
]
},
{
"id": "33.2",
"lesson": 33,
"q": "One iOS test fails about once in twenty runs. What do you do?",
"o": [
[
"Add an automatic retry, so the build is green",
"A retry also hides real bugs that only happen sometimes.",
false
],
[
"Leave it alone, as 95% is a very good result",
"With ten such tests, almost half of all runs would fail.",
false
],
[
"Find the race or remove the test this week",
"Right. A test that nobody trusts protects nothing.",
true
]
]
},
{
"id": "34.1",
"lesson": 34,
"q": "The release build crashes at start. The debug build is fine. What do you suspect first?",
"o": [
[
"R8 removed or renamed something that is needed",
"Right. Read the stack trace with the mapping file, then add a keep rule.",
true
],
[
"The upload key belongs to a different account",
"That would stop the upload, not the app.",
false
],
[
"The version code is lower than the one before",
"Then it could not be installed as an update at all.",
false
]
]
},
{
"id": "34.2",
"lesson": 34,
"q": "Version 2.1 deletes notes. 10% of users have it. What do you do first?",
"o": [
[
"Remove the app from the store until it is fixed",
"New users cannot install it, and the affected ones still have the bad version.",
false
],
[
"Send all users an email that explains the bug",
"Useful later. More people are getting the bad version right now.",
false
],
[
"Halt the rollout, then prepare a fixed version",
"Right. First stop the damage from growing. Then fix it and write down what happened.",
true
]
]
},
{
"id": "35.1",
"lesson": 35,
"q": "In the interview you are asked: \"What happens if two people edit the same note?\" What is the strongest answer?",
"o": [
[
"\"We use Room and Ktor, so it is all handled\"",
"Libraries store and send. They do not decide which edit wins.",
false
],
[
"\"Fields are merged; lost text is kept and shown\"",
"Right. You name the rule, the cost, and what the user sees.",
true
],
[
"\"The last write wins, as it is the simplest way\"",
"It is honest, but be ready to say whose work disappears, and who finds out.",
false
]
]
},
{
"id": "35.2",
"lesson": 35,
"q": "Which line belongs in your README and your CV?",
"o": [
[
"\"Improved sync speed by 40% with clean design\"",
"If you did not measure it, do not write it. One question reveals it.",
false
],
[
"\"Used Kotlin, Ktor, Room, Koin, Compose, SKIE\"",
"A list of names does not show that you solved anything.",
false
],
[
"\"Offline edits merge by field; 33 tests cover it\"",
"Right. It is specific and true, and anyone can open the repository and check.",
true
]
]
},
{
"id": "36.1",
"lesson": 36,
"q": "Two teams each ship their own Kotlin framework in one iOS app. What breaks?",
"o": [
[
"Nothing, as each framework is independent",
"Independent is the problem: the same class exists twice as two different types.",
false
],
[
"Shared types do not match, and state is doubled",
"Right. The app also carries two runtimes. One umbrella solves it.",
true
],
[
"Xcode refuses to link more than one framework",
"It links them happily. The trouble starts while the app runs.",
false
]
]
},
{
"id": "36.2",
"lesson": 36,
"q": "<code>feature:chat</code> needs something from <code>feature:profile</code>. What do you do?",
"o": [
[
"Add the dependency, as it is only a single class",
"That is how a web of features starts. Soon none can be built or changed alone.",
false
],
[
"Copy the class, so that both features stay apart",
"Now each fix has to be made twice.",
false
],
[
"Move that part to <code>core</code>, or use an interface",
"Right. Features stay independent, and the shared piece has a clear home.",
true
]
]
},
{
"id": "37.1",
"lesson": 37,
"q": "A build with no changes takes 40 seconds. Where do you look?",
"o": [
[
"In the profile, for tasks that run every time",
"Right. With no changes, nearly all tasks should be up to date. One that writes a timestamp is a typical culprit.",
true
],
[
"In the source code, for very large Kotlin files",
"They matter when code is compiled. Nothing should compile here.",
false
],
[
"In the settings, to double the heap for Gradle",
"Perhaps, but you do not yet know that memory is the limit.",
false
]
]
},
{
"id": "37.2",
"lesson": 37,
"q": "Which change most often makes daily iOS work faster?",
"o": [
[
"Upgrade every library to its very latest version",
"It may help or hurt. It is not a plan.",
false
],
[
"Move all of the shared code into a single module",
"Then each change recompiles everything.",
false
],
[
"Link debug for one target, and never release",
"Right. Release linking for two targets is the most common waste.",
true
]
]
},
{
"id": "38.1",
"lesson": 38,
"q": "You add <code>limit: Int = 50</code> to a public function. Is this safe for existing users?",
"o": [
[
"Yes, because the default value covers old callers",
"Only for Kotlin code that is compiled again.",
false
],
[
"No, Swift has no defaults and must pass it now",
"Right. Add an overload with the old signature, or put options in a small class.",
true
],
[
"Yes, provided the parameter is the last one given",
"The position does not matter to Swift. It has to pass all of them.",
false
]
]
},
{
"id": "38.2",
"lesson": 38,
"q": "What is the main value of committing the API dump?",
"o": [
[
"API changes are visible in every pull request",
"Right. A diff in <code>api/</code> starts the conversation before the merge, not after the release.",
true
],
[
"It makes the published framework a bit smaller",
"It has no effect on the output.",
false
],
[
"It writes the documentation for the iOS team",
"It lists signatures. Threads, lifetime and errors still have to be explained.",
false
]
]
},
{
"id": "39.1",
"lesson": 39,
"q": "Shadow mode shows that the old code rounds prices wrongly. What do you do?",
"o": [
[
"Fix it in the new code, as that is an improvement",
"Prices change on switch day, and nobody agreed to that.",
false
],
[
"Copy the behaviour, then raise it as a decision",
"Right. First migrate without a change. Then change on purpose, visibly.",
true
],
[
"Ignore it, since the difference is only one cent",
"A cent times a million orders is a letter from the auditor.",
false
]
]
},
{
"id": "39.2",
"lesson": 39,
"q": "Which first piece gives a KMP migration the best start?",
"o": [
[
"The validation rules that differ between apps",
"Right. Small, no UI, and both teams already feel the pain.",
true
],
[
"The login flow, since every user goes through it",
"A mistake locks everybody out. It is a poor place to learn.",
false
],
[
"All of the network code, to finish the hard part",
"Months pass before anyone sees a benefit.",
false
]
]
},
{
"id": "40.1",
"lesson": 40,
"q": "iOS users report that the app \"just closes\". Your crash tool shows nothing. What is likely?",
"o": [
[
"The users close the app and do not remember it",
"Possible once. Not as a pattern in the reviews.",
false
],
[
"The system ended it for using too much memory",
"Right. No exception is thrown, so nothing is reported. Look at images and caches first.",
true
],
[
"The crash tool was not added to the shared module",
"It should catch crashes from Kotlin too. This was no crash.",
false
]
]
},
{
"id": "40.2",
"lesson": 40,
"q": "You made a screen 30% faster on your own phone in debug. What can you claim?",
"o": [
[
"That the screen is now 30% faster for the users",
"Their phones and their build are different.",
false
],
[
"Nothing, as performance cannot be measured at all",
"It can: release build, a slow phone, many runs.",
false
],
[
"Nothing yet: measure a release on a slow phone",
"Right. Then report the median and the slowest runs, before and after.",
true
]
]
},
{
"id": "41.1",
"lesson": 41,
"q": "iOS crash reports show addresses such as 0x1045f3a2c. What is missing?",
"o": [
[
"A debug build, which has to be sent to all users",
"You never ship debug builds for this.",
false
],
[
"The dSYM that belongs to that exact build",
"Right. Upload it from CI with each release. The UUIDs must match.",
true
],
[
"A newer phone, as old ones cannot store any names",
"The phone never has the names. The dSYM does.",
false
]
]
},
{
"id": "41.2",
"lesson": 41,
"q": "A fix makes the bug disappear, but nobody can say why. What now?",
"o": [
[
"Keep going until you can explain the cause",
"Right. A bug that you do not understand has only moved.",
true
],
[
"Merge it now, because the users are waiting for it",
"Perhaps, to stop the damage. But the ticket stays open.",
false
],
[
"Revert it, since unexplained changes are not good",
"It may help users today. The missing piece is the explanation.",
false
]
]
},
{
"id": "42.1",
"lesson": 42,
"q": "A map service needs an API key in the app. How do you protect it?",
"o": [
[
"Hide it in Kotlin/Native code, where it is safe",
"A string in a binary takes minutes to find.",
false
],
[
"Limit it to your app and to one use, at the vendor",
"Right. It will be seen, so make it worthless elsewhere. Set a spending limit too.",
true
],
[
"Encrypt it, and keep the password in the source",
"Then the password is the secret, and it is in the app.",
false
]
]
},
{
"id": "42.2",
"lesson": 42,
"q": "The app hides the \"Delete team\" button from normal members. Is that enough?",
"o": [
[
"Yes, because users cannot tap what is not there",
"They can send the request without your app.",
false
],
[
"Yes, if the check is in shared code on both phones",
"It is still running on a phone you do not control.",
false
],
[
"No, the server must refuse the request as well",
"Right. Hiding it is good design. Refusing it is security.",
true
]
]
},
{
"id": "43.1",
"lesson": 43,
"q": "A new sync engine is at 5%. Its group has 0.4 points more crashes. What do you do?",
"o": [
[
"Switch it off now, and look for the cause after",
"Right. It costs users nothing. That is why you built the flag.",
true
],
[
"Raise it to 20%, to get numbers you can rely on",
"You would add people to something that looks harmful.",
false
],
[
"Wait for the next release, with a fix included",
"Users crash for days, although one switch would stop it.",
false
]
]
},
{
"id": "43.2",
"lesson": 43,
"q": "Why should the flag's name be part of the hash?",
"o": [
[
"It makes the calculation harder to guess by users",
"It is not a secret, and does not need to be.",
false
],
[
"Else the same people get every new risk first",
"Right. With only the user id, the same 5% would test everything.",
true
],
[
"It is required, so that the hash is long enough",
"The length of the input does not matter here.",
false
]
]
},
{
"id": "44.1",
"lesson": 44,
"q": "What do you do first when you are asked to design a chat app?",
"o": [
[
"Draw the layers, from UI through to the database",
"You do not know yet what the app must do.",
false
],
[
"Name the libraries that you would like to use",
"It shows what you know, not how you think.",
false
],
[
"Ask about users, scale, offline and the limits",
"Right. Two minutes of questions can change the whole drawing.",
true
]
]
},
{
"id": "44.2",
"lesson": 44,
"q": "Which sentence sounds most senior?",
"o": [
[
"\"Polling is enough, unless updates must be fast\"",
"Right. It takes a position and names the fact that would change it.",
true
],
[
"\"WebSockets are the best choice for modern apps\"",
"Best for what? There is no reason and no cost.",
false
],
[
"\"It depends on many things, so I cannot decide\"",
"It does depend. Say on what, and then choose.",
false
]
]
},
{
"id": "45.1",
"lesson": 45,
"q": "A colleague's change works but is not how you would write it. What do you do?",
"o": [
[
"Ask for your version, to keep the code consistent",
"Taste is not a defect. This costs goodwill and a day.",
false
],
[
"Approve it, and offer your idea as a suggestion",
"Right. Block for real problems only. People will then take your blocks seriously.",
true
],
[
"Approve it without a comment, to stay friendly",
"You lose a chance for both of you to learn something.",
false
]
]
},
{
"id": "45.2",
"lesson": 45,
"q": "Why does an ADR need a section on what the decision costs?",
"o": [
[
"So that the people who disagreed feel included",
"A pleasant side effect, but not the purpose.",
false
],
[
"So that the management can check the total budget",
"An ADR is about technical effects. It is not a budget.",
false
],
[
"So that later readers know when to reconsider it",
"Right. When the cost grows or the reason disappears, it is time for a new decision.",
true
]
]
},
{
"id": "46.1",
"lesson": 46,
"q": "An interviewer asks something you do not know. What is best?",
"o": [
[
"Say so, then reason aloud from what you do know",
"Right. They see how you deal with the unknown, and you do that every week at work.",
true
],
[
"Give a confident answer and move on very quickly",
"The next question goes deeper, and your other answers lose their value.",
false
],
[
"Say you do not know, and wait for the next topic",
"Honest, but they learn nothing about how you think.",
false
]
]
},
{
"id": "46.2",
"lesson": 46,
"q": "Which story shows senior behaviour best?",
"o": [
[
"\"I rewrote the module alone over one weekend\"",
"It shows energy. A team may hear \"nobody else knew about it\".",
false
],
[
"\"I saw the risk, agreed a limit, and we stopped\"",
"Right. You used judgement before the damage, with other people, and it had an effect.",
true
],
[
"\"I always finish my tickets before the deadline\"",
"That is expected from anyone, and it says nothing about judgement.",
false
]
]
},
{
"id": "47.1",
"lesson": 47,
"q": "Your design is finished. A colleague finds a serious hole in it. What is a good reaction?",
"o": [
[
"Defend it, as you have thought about it for longer",
"Then people stop telling you about holes.",
false
],
[
"Start again from the beginning, to be on the safe side",
"One hole rarely means that everything is wrong.",
false
],
[
"Thank them, change it, and note why in the ADR",
"Right. It was found on paper, where it costs an hour, not in production.",
true
]
]
},
{
"id": "47.2",
"lesson": 47,
"q": "All milestones pass. When is PulseSync finished as a senior project?",
"o": [
[
"When others can run, judge and change it",
"Right. The reasons are written down, the risks are known, and it does not depend on you.",
true
],
[
"When the test coverage has reached 100 percent",
"Coverage says that lines ran. It says nothing about decisions.",
false
],
[
"When it uses every technique from this course",
"A senior leaves out what the problem does not need.",
false
]
]
}
];
