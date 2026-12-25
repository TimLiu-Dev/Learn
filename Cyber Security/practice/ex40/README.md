# ex40: stop a dangerous change (Lesson 40, optional)

Work in `practice/ex40`. You need only Python 3. The plans were written by hand in Terraform's format, and are shorter than real ones.

1. **Read** `plans/change.json`. Find the problems without a program. There are six, and one value that nobody knows yet.
2. **Test:** `python3 judge.py`
3. **Complete** `starter/policy.py`. All rules are in the comment.
4. **Run:** `python3 starter/policy.py plans/change.json; echo $?`
5. **Compare** with `solution/policy.py`.

**With a real plan** (optional): `terraform plan -out plan.out`, then `terraform show -json plan.out > plan.json`. Do not share this file. It can contain secrets.

**Think**

- One pull request contains a dangerous change *and* an exception for it. Who has to notice this? (Project 3)
- Your policy knows four types of resources. The cloud has hundreds. What do you do: write more rules, use ready ones, or forbid unknown types?

**Portfolio:** the policy with its tests, and one before and after message: "Policy SG-017 violated" and yours.
