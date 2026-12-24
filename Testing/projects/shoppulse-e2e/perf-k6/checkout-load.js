// Load test for PulseOrder (lesson 0020).
//   1. In ../pulseorder-spring-boot: ./gradlew dev
//   2. Here: k6 run perf-k6/checkout-load.js        a short try: k6 run -e DURATION=10s perf-k6/checkout-load.js
// Only against your own server. The limits below are examples: measure first, then choose limits that fit your service.
import http from "k6/http";
import { check, sleep } from "k6";
import exec from "k6/execution";

const BASE_URL = __ENV.BASE_URL || "http://localhost:8080";
const DURATION = __ENV.DURATION || "1m";
const SKUS = ["TEA-1", "COFFEE-1", "HONEY-1"];

export const options = {
  scenarios: {
    // A fixed number of people who look around. If the server gets slow, they also ask less often.
    browse: {
      executor: "ramping-vus",
      exec: "browse",
      stages: [
        { duration: "10s", target: 20 },
        { duration: DURATION, target: 20 },
        { duration: "5s", target: 0 },
      ],
    },
    // A fixed number of orders per second, no matter how slow the server is. Real customers do not wait for each other.
    buy: {
      executor: "constant-arrival-rate",
      exec: "buy",
      rate: 10,
      timeUnit: "1s",
      duration: DURATION,
      preAllocatedVUs: 20,
      maxVUs: 50,
    },
  },
  // If one of these is not met, k6 ends with an error code and the CI job fails.
  thresholds: {
    checks: ["rate>0.99"],
    http_req_failed: ["rate<0.01"],
    "http_req_duration{scenario:browse}": ["p(95)<300"],
    "http_req_duration{scenario:buy}": ["p(95)<500", "p(99)<1000"],
    dropped_iterations: ["count<10"], // k6 could not start enough orders: the result would look better than it is
  },
};

/** Runs once before the load. What it returns is given to every scenario. */
export function setup() {
  const login = http.post(`${BASE_URL}/dev/login`, JSON.stringify({ username: "ana", password: "ana-pass" }), {
    headers: { "Content-Type": "application/json" },
  });
  if (login.status !== 200) exec.test.abort(`Login failed with status ${login.status}. Is the dev server running?`);
  return { token: String(login.json("token")), run: Date.now() };
}

export function browse() {
  const response = http.get(`${BASE_URL}/api/catalog`);
  check(response, {
    "catalog: status is 200": (r) => r.status === 200,
    "catalog: has products": (r) => r.status === 200 && String(r.body).includes('"sku"'),
  });
  sleep(0.5);
}

/** @param {{ token: string, run: number }} data */
export function buy(data) {
  const sku = SKUS[exec.scenario.iterationInTest % SKUS.length];
  const response = http.post(`${BASE_URL}/api/orders`, JSON.stringify({ items: [{ sku, quantity: 1 }], promoCode: null }), {
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${data.token}`,
      "Idempotency-Key": `k6-${data.run}-${exec.scenario.iterationInTest}`, // a new key is a new order
    },
  });
  check(response, {
    "order: status is 201": (r) => r.status === 201,
    "order: is paid": (r) => r.status === 201 && r.json("status") === "PAID",
  });
}
