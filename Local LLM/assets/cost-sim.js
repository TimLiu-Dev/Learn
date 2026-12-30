// Calculator: own machine, rented GPU or hosted API.   <section class="sim cost-sim"></section>
// Prices: current/facts.js. Mac: measured for Lesson 51, 8 parallel answers, 309 tokens/s at 107 W.
function monthlyCosts({ million, ratio, price, kwh, rate, speed, work }) {
  const { hosted, gpus: rented, monthly } = window.FACTS.prices;
  const MONTH = 30, machines = (tokensPerSecond) => Math.max(1, Math.ceil((million * 1e6) / (tokensPerSecond * 86400)));
  const hours = (million * 1e6) / 309 / 3600; // GPU hours of the Mac in one day
  const macs = machines(309), gpus = machines(speed);
  return [
    { name: "Your own machine", cost: (macs * price) / 36 + hours * MONTH * 0.107 * kwh + work * rate, count: macs, load: hours / 24 / macs },
    { name: "Rented GPU, day and night", cost: gpus * rented[monthly].price * 24 * MONTH + work * rate, count: gpus, load: (million * 1e6) / (speed * 86400 * gpus) },
    { name: "Hosted API", cost: million * MONTH * (hosted.written + hosted.read * ratio), count: 0, load: null },
  ];
}

document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  document.querySelectorAll(".cost-sim").forEach((section) => {
    const steps = [0.01, 0.03, 0.1, 0.3, 1, 3, 10, 20, 50, 100, 200];
    const amount = el("input", { type: "range", min: 0, max: steps.length - 1, value: 3 }), amountText = el("span");
    const number = (value, step, min = 0) => el("input", { type: "number", value, step, min });
    const ratio = number(5, 1), price = number(window.FACTS.prices.mac, 100), kwh = number(0.19, 0.01), speed = number(2000, 100, 1), work = number(2, 1), rate = number(50, 5);
    const out = el("div", { ariaLive: "polite" });
    const dollars = (x) => `$${x.toLocaleString("en", { maximumFractionDigits: x < 10 ? 2 : 0 })}`;
    const draw = () => {
      const million = steps[amount.value];
      amountText.textContent = `Written per day: ${(million * 1e6).toLocaleString("en")} tokens`;
      const rows = monthlyCosts({ million, ratio: +ratio.value, price: +price.value, kwh: +kwh.value, speed: Math.max(1, +speed.value), work: +work.value, rate: +rate.value });
      const best = Math.min(...rows.map((r) => r.cost));
      out.replaceChildren(el("div", { className: "table" }, el("table", {},
        el("thead", {}, el("tr", {}, ...["", "Cost per month", "Per million written tokens", "Machine is busy"].map((textContent, i) => el("th", { textContent, className: i ? "n" : "" })))),
        el("tbody", {}, ...rows.map((r) => el("tr", {},
          el("td", {}, r.cost === best ? el("strong", { textContent: r.name }) : r.name),
          el("td", { className: "n", textContent: dollars(r.cost) }),
          el("td", { className: "n", textContent: dollars(r.cost / (million * 30)) }),
          el("td", { className: "n", textContent: r.load === null ? "–" : `${r.load < 0.01 ? "under 1" : Math.round(r.load * 100)}%${r.count > 1 ? `, ${r.count} machines` : ""}` })))))));
    };
    const field = (text, input) => el("label", {}, text, input);
    [amount, ratio, price, kwh, speed, work, rate].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, field(amountText, amount), field("Tokens read for each written token", ratio), field("Price of the machine, $ (0 if you have it)", price),
      field("Electricity, $ per kWh", kwh), field("Rented GPU: tokens/s from your load test", speed), field("Your work for it, hours per month", work), field("Price of one hour of work, $", rate)), out);
    draw();
  });
});
