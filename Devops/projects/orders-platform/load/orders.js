import http from "k6/http";
import { check } from "k6";

// Usage: k6 run -e ENV=prod load/orders.js
const env = __ENV.ENV || "staging";

export const options = {
  scenarios: {
    steady: { executor: "constant-arrival-rate", rate: 10, timeUnit: "1s", duration: __ENV.DURATION || "5m", preAllocatedVUs: 10 },
  },
  thresholds: {
    http_req_failed: ["rate<0.01"],
    http_req_duration: ["p(95)<300"],
  },
};

export default function () {
  const res = http.get("http://127.0.0.1:8080/api/orders", { headers: { Host: `${env}.orders.local` } });
  check(res, { "status is 200": (r) => r.status === 200 });
}
