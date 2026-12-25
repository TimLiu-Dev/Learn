(window.CARDS ??= {})["0029"] = [
  { q: "Why can prompt injection not be solved with a better prompt?", a: "The model gets instructions and data in the same stream of text. There is no safe border between them. So assume that it will be fooled, and limit what it can do." },
  { q: "Which three things together are dangerous for an AI assistant?", a: "Access to private data, content from strangers, and a way to send something out. Remove at least one of them for each task." },
  { q: "Who decides whether a tool call is allowed?", a: "Normal code outside the model, with the rights of the logged in user. Never the model, and never a rule in the prompt." },
  { q: "When does a person have to confirm?", a: "For actions that cost money, leave the house, or cannot be undone. The question shows the real values from the call, not a summary by the model." },
  { q: "How do you treat the answer of a model?", a: "Like input from a stranger: escape it in HTML, never run it as SQL or a command, and load no pictures from foreign addresses in it." }
];
