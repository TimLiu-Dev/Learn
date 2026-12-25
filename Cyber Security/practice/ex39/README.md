# ex39: the doorman of the cluster (Lesson 39, optional)

Work in `practice/ex39`. Part 1 needs only Python 3.

## Part 1: your own policy

1. **Read** the rules in `starter/admit.py`. The function there looks at only one of them, and crashes easily.
2. **Test:** `python3 judge.py`
3. **Complete** it. Two of the tests are attacks: the dangerous setting hides in places that people forget.
4. **Compare** with `solution/admit.py`.

**Think:** what must happen when your policy crashes? In Kubernetes, `failurePolicy: Fail` or `Ignore` decides about this. What is the price of each one?

## Part 2: the built-in one (optional, was not tested with the course)

You need Docker, [kind](https://kind.sigs.k8s.io/) and kubectl.

```
kind create cluster --name practice
kubectl create namespace splitsafe
kubectl label namespace splitsafe pod-security.kubernetes.io/enforce=restricted
kubectl -n splitsafe run test --image=nginx        # read the message
kind delete cluster --name practice
```

Compare the message with the list from your program. Which of your rules does the built-in policy not know? (Hint: images.) You would write this one as a ValidatingAdmissionPolicy.

**Portfolio:** the policy with its tests, and three sentences on how you would introduce it for 40 old services.
