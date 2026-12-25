(window.CARDS ??= {})["0030"] = [
  { q: "How do you treat a finding from a model?", a: "As a claim, not as a fact. It becomes a finding when you have repeated it or shown the way from source to sink in the code." },
  { q: "Which work can you hand to a model with a good feeling?", a: "Work whose result is easy to check: drafts, test cases, explanations of code, a list of questions. Be careful with everything that you could not judge yourself." },
  { q: "Which two numbers do you measure for an AI reviewer?", a: "Precision: how many claims were true. Recall: how many of the known bugs it found. Use code whose bugs you know, and which the model has not seen." },
  { q: "What must you clarify before you put code into a model?", a: "Does the company allow this tool for this data? Never give it customer data, secrets or unpublished findings without permission." },
  { q: "Why ask the model for evidence in a fixed form?", a: "File, line, input, path, expected effect. A claim that cannot fill this form is quickly thrown away, and the others are quickly checked." }
];
