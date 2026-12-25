(window.CARDS ??= {})["0025"] = [
  { q: "What is a property in testing?", a: "A sentence that must be true for every input, such as: it never crashes, or reading what was written gives the same value." },
  { q: "Why must a fuzzer know its seed?", a: "With the same seed, it creates the same inputs. Only then can you repeat a failure and prove the repair." },
  { q: "What does shrinking mean?", a: "Making a failing input smaller as long as it still fails. Three characters show the cause much better than three thousand." },
  { q: "Which code should be fuzzed first?", a: "Code that takes complicated input from strangers: parsers, importers, decoders, and everything written by hand for a format." },
  { q: "What does a scanner such as ZAP miss?", a: "Everything that needs meaning: foreign receipts, wrong roles, wrong amounts. And everything behind a login, if you do not log it in." }
];
