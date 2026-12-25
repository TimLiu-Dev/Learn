(window.CARDS ??= {})["0013"] = [
  { q: "Source, sink, check: what do these words mean in a code review?", a: "Source: where input enters. Sink: where it can do harm, such as a query, a command or HTML. Check: what stands between them. A path from source to sink without the right check is a finding." },
  { q: "Which bugs does searching for sinks not find?", a: "The missing ones: no ownership check, no limit, no expiry, no log. For these, compare with a similar function and ask what is absent." },
  { q: "Why read the removed lines of a diff?", a: "A removed check is a new vulnerability, and the new code alone looks clean." },
  { q: "What belongs into a good review comment?", a: "The place, what an attacker can do, a suggested fix, and whether it blocks the merge. It is about the code, never about the person." },
  { q: "In what order do you review a large change?", a: "First what it is for and what an attacker wants. Then entry points and changed permissions, then sinks, then what is missing, and style last or never." }
];
