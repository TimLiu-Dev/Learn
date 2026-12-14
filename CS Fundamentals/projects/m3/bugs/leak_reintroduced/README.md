# leak_reintroduced (applied to solution_kotlin)

Change in `Analyzer.kt`: parsed lines are memoised in a static map that is never cleared,
exactly like the patient's ParseCache ("logs repeat a lot"). Every line is unique (it has a
millisecond timestamp), so the map ends up holding the whole file.

```diff
-        val r = parser.parse(line)
+        val r = ParsedLines.getOrParse(line, parser)
+
+object ParsedLines {
+    private val cache = HashMap<String, LogLine?>()
+    fun getOrParse(line: String, parser: LineParser): LogLine? { ... cache[line] = parsed ... }
+}
```

It is still fast (stage 3 passes at 59x), which is the point: speed tests do not find leaks.

Checker output:

```
FAIL stage 4 · finishes the 1,000,000-line log in a 64 MB heap (JAVA_OPTS=-Xmx64m)
       Your program ran out of memory:
              Exception in thread "main" java.lang.OutOfMemoryError: Java heap space
              	at clinic.LineParser.parse(LineParser.kt:37)
              	at clinic.ParsedLines.getOrParse(Analyzer.kt:126)
       Hint: something keeps every line or every request alive: ...
```
