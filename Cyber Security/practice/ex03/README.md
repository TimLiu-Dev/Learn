# ex03: scan and investigate (Lesson 3)

You need Python 3 (`python3 --version`) and nothing else. Run every command in `practice/ex03`. The scope is `127.0.0.1` only.

## 1. What is open?

1. Start the lab in one terminal: `python3 lab.py`. It says which ports are planned.
2. In a second terminal, ask the machine itself: `lsof -nP -iTCP -sTCP:LISTEN | grep :83`
3. Now look from outside. Complete `starter/scan.py`, then run it: `python3 starter/scan.py 127.0.0.1 8300 8399`
4. One port is not in the plan. Talk to it and find out what it is: `nc 127.0.0.1 PORT`

Optional: install [Nmap](https://nmap.org/download.html) and compare: `nmap -p 8300-8399 127.0.0.1` (not tested on this computer).

## 2. What happened last night?

`access.log` has about 1,800 lines. Get a feeling for it first:

```sh
head -3 access.log
grep -c "POST /login" access.log
grep "POST /login" access.log | grep " 401$" | awk '{print $2}' | sort | uniq -c | sort -rn | head
```

The last command counts failed logins per address. One of the top addresses is harmless. Which one, and how can you tell?

Now complete `starter/stuffing.py`. It must find the attackers and leave the harmless address alone.

## 3. Check

Stop `lab.py`, then:

```sh
python3 check.py
```

It uses other ports and a second log, so fixed answers do not pass. One good answer is in `solution/`.

## 4. Portfolio

Write `findings/ex03.md` as a short incident note: what happened and when (with times from the log), which accounts are affected, what you would do in the next hour, and what would have stopped it. Half a page.
