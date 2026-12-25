# ex11: four imports (Lesson 11)

`ex11/starter/src/main/kotlin/ex11/Imports.kt` takes a link, a photo, an XML file and a settings file from strangers. Run the commands in the `practice` folder.

1. **Review.** For each function, write one sentence: who decides what, and what could they choose?
2. **Attack:** `./gradlew :ex11:starter:test`. The tests are numbered like the functions.
3. **Repair:**
   1. `preview`: only https, all addresses public, connect to the checked address, at most 3 redirects. Look at the methods of `java.net.InetAddress`. Which internal ranges does it not know?
   2. `savePhoto`: check the first bytes (JPEG: `FF D8 FF`, PNG: `89 50 4E 47 0D 0A 1A 0A`), the size, and choose your own name.
   3. `shopOf`: one line is enough.
   4. `importSettings` and `exportSettings`: you may change the format completely. No Java objects.
4. **Compare** with `ex11/solution/`.

**Think further:** the solution for photos checks only the first bytes. Build a file in your head that passes and is still dangerous when a browser opens it. Which two measures from the lesson protect you then?

**Portfolio:** `findings/ex11.md`, one finding about the preview. Explain to a manager why "the server can open links" is worse than it sounds. Class: [CWE-918](https://cwe.mitre.org/data/definitions/918.html).
