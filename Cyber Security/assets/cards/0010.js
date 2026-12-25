(window.CARDS ??= {})["0010"] = [
  { q: "What is XSS, and what can the attacker's script do?", a: "Input is shown as HTML and runs as a script in the victim's browser. It can do everything the user can do on this site, even when the cookie is HttpOnly." },
  { q: "What is the main fix for XSS?", a: "Escape for the place where the value is shown: HTML text, attribute, URL, script. Use a template engine that does it by default. Check links for https." },
  { q: "What does CSRF use, and what stops it?", a: "The browser adds the cookie to requests that another site starts. SameSite cookies, a check of Origin, and a token in the form stop it. GET must never change data." },
  { q: "What does CORS do, and what does it not do?", a: "It relaxes the browser's same-origin rule, so that chosen other sites may read replies. It protects no server: curl ignores it." },
  { q: "What is a Content Security Policy good for?", a: "A second layer against XSS: the browser runs only scripts that the policy allows. It needs script-src without 'unsafe-inline'." },
  { q: "Does an API with bearer tokens need CSRF protection?", a: "Usually not, because the browser does not add an Authorization header by itself. Cookies are what makes CSRF possible." }
];
