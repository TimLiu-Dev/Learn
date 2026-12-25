# The practice incident

Plan 90 minutes without a break. You need a clock, a sheet of paper, and `events.jsonl` (created with `python3 make_log.py`). Open the cards one after the other, only when the time has come.

If you can, do it with a friend, or with your AI teacher: "Read me the cards of this exercise one by one. Play the manager who calls every 15 minutes. Do not help me."

<details><summary>Card 1, minute 0</summary>

It is Friday, 5 February 2027, 20:45 UTC. The support team writes: "A customer says that the balances of her group *Clinic costs* can be seen in a public forum. She has never shared anything. Her name is Ana, and she owns the groups 7 and 12."

Who leads? What do you write down first? What do you look for in the log?
</details>

<details><summary>Card 2, minute 15</summary>

The manager calls: "Is it one customer, or all of them? I need one sentence."

Answer with what the log shows. Say what you do not know.
</details>

<details><summary>Card 3, minute 30</summary>

Somebody in the team proposes: "Let us switch off all links, for everybody, until Monday."

Decide. What does it cost, what does it bring? Is there something smaller? Which other traces of the attacker are still active?
</details>

<details><summary>Card 4, minute 45</summary>

A journalist writes: "Is it true that SplitSafe lost the medical data of thousands of people?"

Who answers? What must not be said? What do you give to the person who answers?
</details>

<details><summary>Card 5, minute 60</summary>

The first hour is over. Write in the last 30 minutes: the timeline, the message to Ana, and the review with three improvements.
</details>

<details><summary>What the log contains (only after your own work)</summary>

- 18:02:00 to 18:04:12: wrong passwords for 34 accounts from 203.0.113.9.
- 18:03:30: login for user 1 (Ana) from this address. Her normal address is 192.0.2.1.
- 18:04:10 and 18:04:40: two new links, for group 7 and group 12.
- 18:06:00: a payment of 500.00 fails, there is not enough money. 18:06:20: a payment of 99.00 goes through.
- From 19:30 on: the link of group 12 is opened 212 times, from many addresses. The link of group 7 was opened once, in the morning, by a friend with Ana's own link.

**Good first steps:** end all sessions of user 1, withdraw the links of groups 7 **and** 12, block the address, save the log, stop the payment of 99.00 if it is still possible. Then look for other accounts from the same address: there is only this one.

**Easy to miss:** the link of group 7. Nobody complained about it, but it is just as open. And the payment.

**Not known:** where the attacker had the password from, and who saw the balances. "Clinic costs" may be health data, so the legal team must look at the 72 hours of the GDPR today, not on Monday.

**Switching off all links** would hit every customer, although only two links are affected. If there were signs of more taken accounts, it would be right.

**Improvements that fit:** an alert for the spraying, which rings at 18:03 instead of 20:45. A message to the user after a login from a new device, and after a new link. A second factor before links are created.
</details>
