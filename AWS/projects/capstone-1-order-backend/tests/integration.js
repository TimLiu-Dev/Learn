"use strict";
// Integration tests against a running stack with fresh seed data (docker compose up).
// Usage: API_URL=http://localhost:3000 node tests/integration.js

const assert = require("node:assert/strict");
const crypto = require("node:crypto");
const { test } = require("node:test");

const API_URL = process.env.API_URL || "http://localhost:3000";

async function postOrder(key, body) {
  const res = await fetch(API_URL + "/orders", {
    method: "POST",
    headers: { "content-type": "application/json", "idempotency-key": key },
    body: JSON.stringify(body)
  });
  return { status: res.status, replay: res.headers.get("x-idempotent-replay"), body: await res.json() };
}

async function getJson(path) {
  return (await fetch(API_URL + path)).json();
}

async function waitForStatus(orderId, expected, timeoutMs) {
  const deadline = Date.now() + timeoutMs;
  let status;
  while (Date.now() < deadline) {
    status = (await getJson("/orders/" + orderId)).status;
    if (status === expected) return;
    await new Promise((resolve) => setTimeout(resolve, 200));
  }
  assert.fail(`order ${orderId} is ${status}, expected ${expected}`);
}

test("retry with the same key replays the order and deducts stock once", async () => {
  const key = crypto.randomUUID();
  const first = await postOrder(key, { sku: "SKU-KB-01", qty: 2 });
  const retry = await postOrder(key, { qty: 2, sku: "SKU-KB-01" });
  assert.equal(first.status, 201);
  assert.equal(retry.status, 201);
  assert.equal(retry.replay, "true");
  assert.equal(retry.body.orderId, first.body.orderId);
  assert.equal(retry.body.remainingStock, first.body.remainingStock);

  const conflict = await postOrder(key, { sku: "SKU-KB-01", qty: 5 });
  assert.equal(conflict.status, 422);
  await waitForStatus(first.body.orderId, "CONFIRMED", 10000);
});

test("40 concurrent buyers of 3 units cannot oversell 100 units", async () => {
  const results = await Promise.all(
    Array.from({ length: 40 }, () => postOrder(crypto.randomUUID(), { sku: "SKU-MS-02", qty: 3 }))
  );
  // Losers of the version race may get a retryable 409, so assert the invariant, not a count of winners.
  assert.ok(results.every((r) => r.status === 201 || r.status === 409));
  const sold = results.filter((r) => r.status === 201).length * 3;
  const left = Math.min(...results.filter((r) => r.status === 201).map((r) => r.body.remainingStock));
  assert.ok(sold > 0 && sold <= 100);
  assert.equal(left, 100 - sold);
});

test("an oversized body gets a readable 413", async () => {
  const res = await postOrder(crypto.randomUUID(), { sku: "x".repeat(200000), qty: 1 });
  assert.equal(res.status, 413);
});

test("a poison order ends in the DLQ", async () => {
  const res = await postOrder(crypto.randomUUID(), { sku: "SKU-POISON-99", qty: 1 });
  assert.equal(res.status, 201);
  await waitForStatus(res.body.orderId, "FAILED_DLQ", 30000);
});
