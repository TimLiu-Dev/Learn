# Threat model: SplitSafe

Author: ...  Date: ...  Version: 1

## 1. What are we working on?

(Describe the system in five sentences. Add your drawing: a photo of paper is fine, or a Mermaid diagram as below.)

```mermaid
flowchart LR
  app[Android app] -- "1 login" --> api((API))
  api -- "?" --> db[(Database)]
```

Flows (number, from, to, data, crosses a boundary?):

| Flow | From | To | Data | Boundary |
|---|---|---|---|---|
| 1 | Android app | API | email, password | yes |

What do we protect? (the three things whose loss would hurt users or SplitSafe most)

- ...

Assumptions: (what do you take for granted without checking?)

- ...

## 2. What can go wrong, and what do we do about it?

| ID | Flow | STRIDE | Threat | Risk | Answer | Action | Check |
|---|---|---|---|---|---|---|---|
| T1 | 1 | Spoofing | An attacker tries leaked passwords from other companies and takes over accounts | high | reduce | ... | ... |

Accepted risks (ID, reason, accepted by, look again on):

- ...

## 3. Did we do a good job?

(What did you not look at? Who should read this model? When must it be updated?)
