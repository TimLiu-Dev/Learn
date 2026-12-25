(window.CARDS ??= {})["0027"] = [
  { q: "A key was pushed to Git and removed in the next commit. Is it gone?", a: "No. It is in the history, in clones and in forks. Replace the key first. Cleaning the history comes later, if at all." },
  { q: "Why is pull_request_target dangerous?", a: "It runs with the rights and secrets of your repository. If it then checks out and runs the code of the pull request, a stranger's code has your secrets." },
  { q: "How do you use a pull request title in a script safely?", a: "Put it into an environment variable and quote it: env: TITLE, then \"$TITLE\". Never write the expression directly into run." },
  { q: "What is better than a cloud key stored in the CI?", a: "OpenID Connect: the pipeline proves who it is and gets a key for a few minutes. Limit it to one repository and one branch or environment." },
  { q: "What is the order after a leak?", a: "Replace, check the logs for foreign use, remove the cause, tell those affected, then prevent: a scan before the push and in the CI." }
];
