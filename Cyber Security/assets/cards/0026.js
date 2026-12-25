(window.CARDS ??= {})["0026"] = [
  { q: "What is an SBOM, and when do you need it?", a: "A list of all parts in a build, with versions. When the next big vulnerability appears, it answers in minutes: are we affected, and where?" },
  { q: "Four questions before you panic about a CVE in a library?", a: "Is the version affected? Is it in the product or only in the tests? Do we reach the weak code? Is it used by attackers (KEV) or likely to be soon (EPSS)?" },
  { q: "Why is a version tag of a GitHub Action not enough?", a: "The owner, or an attacker with the owner's rights, can move a tag to other code. A full commit SHA cannot be moved." },
  { q: "What is the difference between a lockfile and verification?", a: "A lockfile fixes the version. Verification with checksums or signatures also notices when the file behind this version was replaced." },
  { q: "What did the Trivy attack of March 2026 teach?", a: "Security tools are dependencies too. Nearly all version tags of the action were moved to malicious code. Builds pinned to a safe commit kept the known code. Affected teams had to replace their secrets." }
];
