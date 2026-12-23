# Project 2: Delivery Proof (starter)

A courier photographs a delivered parcel. The photo uploads straight from the phone to S3, gets checked, and its status becomes readable.

The full brief, with milestones and acceptance criteria, is in [the projects page](../../reference/projects.html#project-2). Copy this folder into **your own new repository** before you start.

## What you get

| File | Purpose |
|---|---|
| `src/proofs.py` | Five empty functions: all the decision logic, no AWS calls |
| `tests/test_proofs.py` | Unit tests for them. They fail until you write the code |
| `tests/smoke.py` | Checks your deployed API end to end |

There is no solution file, on purpose: this is portfolio work. When you are stuck, show your teacher the code and the failing test.

## Start

```bash
python3 -m unittest discover -s tests -v
```

## API contract (the smoke test relies on it)

| Call | Success | Failure |
|---|---|---|
| `POST /proofs` with `orderId`, `contentType`, `sizeBytes` | `201` with `proofId` and `uploadUrl` | `400` bad input, `401` no token |
| `PUT <uploadUrl>` with the photo bytes and the same `Content-Type` | `200` from S3 | `403` if the size or type differs from what was declared |
| `GET /proofs/{proofId}` | `200` with `proofId`, `orderId`, `status` | `404` if missing **or not yours** |

`status` is `PENDING`, `READY` or `REJECTED`. The owner always comes from the verified token's `sub` claim, never from the body.

To make S3 enforce the size, include `ContentLength` as well as `ContentType` when you generate the pre-signed `put_object` URL.

## Smoke test

```bash
API_URL=https://<id>.execute-api.us-east-1.amazonaws.com TOKEN=<Cognito access token> python3 tests/smoke.py
```
