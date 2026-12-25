(window.CARDS ??= {})["0024"] = [
  { q: "What are precision and recall?", a: "Precision: how many alarms were real. Recall: how many bugs were found. A rule needs both numbers, measured on code that it was not written for." },
  { q: "What can static analysis see, and what not?", a: "It sees patterns in the code, everywhere and at every change. It does not know what the code should do, so missing or wrong business rules stay invisible." },
  { q: "When do you write your own rule?", a: "When the same mistake appeared twice, and the pattern is specific to your code. First make it impossible by design. A rule is the second best solution." },
  { q: "Where do new rules start: blocking or not?", a: "Not blocking. First measure, tune, and clean up the old findings. Block only when nearly every alarm is real." },
  { q: "What belongs into the message of a rule?", a: "What is wrong, why it matters, and how to repair it in this code base. The reader is a developer with five other things to do." }
];
