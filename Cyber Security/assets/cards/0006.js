(window.CARDS ??= {})["0006"] = [
  { q: "What is user enumeration, and where does it hide?", a: "Finding out which accounts exist. It hides in messages, status codes and response times of login, registration and password reset." },
  { q: "Name five properties of a good password reset token.", a: "Random (SecureRandom), long, stored only as a hash, valid for a short time, and usable once. A newer token makes the older ones useless." },
  { q: "What must happen after a successful password reset?", a: "End the other sessions, delete open reset tokens, tell the user, and keep asking for the second factor. A reset must not switch off MFA." },
  { q: "Why limit logins per account and also per address?", a: "Per account stops many guesses for one person. Per address stops one guess each for many people. Attackers use both." },
  { q: "Which old password rules does NIST now forbid?", a: "Rules about character types (one capital, one symbol) and regular forced changes. Instead: length, and a check against known leaked passwords." },
  { q: "Why must the session ID change at login?", a: "Otherwise an attacker who planted a known ID in the victim's browser before the login shares the session afterwards. This is session fixation." }
];
