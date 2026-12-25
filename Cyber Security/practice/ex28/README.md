# ex28: review a deployment (Lesson 28)

Work in `practice/ex28`. You need only Python 3: no Docker, no cluster, no cloud account. The files are JSON, which Kubernetes accepts just like YAML. This also means: the script checks the text of the files. It does not prove that they run in a real cluster.

**The service.** `link-preview` loads pictures of web pages (you know it from Lesson 11). Facts from the team:

- Only the pods with `app: api` call it, on port 8080.
- It goes to the internet only through the pods with `app: outgoing-proxy`, port 3128. It also needs DNS (`k8s-app: kube-dns` in the namespace `kube-system`, port 53).
- It reads and writes pictures in `splitsafe-previews/pictures/`.
- The secret `link-preview` with the entry `preview-key` exists already.

1. **Read** the three files in `starter/`, and answer the four questions from the lesson in writing.
2. **Check:** `python3 check.py`
3. **Repair** the files until everything passes. Then compare with `solution/`.
4. **Write the review** in `findings/ex28.md`: which three findings come first, and why? For each one, one sentence about what an attacker with the SSRF bug from Lesson 11 could do *before* and *after* the repair.

**Optional:** with Docker and [kind](https://kind.sigs.k8s.io/), start a small cluster and try it out. This part was not tested with the course.

**Portfolio:** the review. The connection "bug in the code, plus rights in the cloud" is what sets it apart from a scanner's report.
