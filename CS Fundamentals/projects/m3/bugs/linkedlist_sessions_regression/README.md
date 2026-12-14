# linkedlist_sessions_regression (applied to solution_java)

Change in `Analyzer.java`: a "tidier" refactor keeps each user's request times in a
`LinkedList<Long>` and counts sessions at the end with `times.get(i)`. Each `get(i)` walks the
list from the nearer end, so the loop is quadratic per user, and the ten heavy users in the
generated log have about 25,000 requests each.

```diff
     private static final class UserSessions {
         int sessions;
-        private long lastMs;
-        void seen(long ms) {
-            if (sessions == 0 || ms - lastMs > SESSION_GAP_MS) sessions++;
-            lastMs = ms;
-        }
+        private final LinkedList<Long> times = new LinkedList<>();
+        void seen(long ms) { times.add(ms); }
+        void count() {
+            sessions = 1;
+            for (int i = 1; i < times.size(); i++)
+                if (times.get(i) - times.get(i - 1) > SESSION_GAP_MS) sessions++;
+        }
     }
```

Output is still correct; only the speed check notices.

Checker output:

```
FAIL stage 3 · at least 5x faster than the patient on 1,000,000 lines
       Only 2.7x faster than the patient (patient 34.72 s, yours 12.64 s; median of 3 after a warm-up; target 10x).
       Profile, don't guess. ...
```
