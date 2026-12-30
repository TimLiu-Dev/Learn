// What came out since current/facts.js was last checked? Reads public pages of GitHub, PyPI and Hugging Face. Changes nothing.
//   node tools/whats-new.mjs                 since the date in facts.js
//   node tools/whats-new.mjs 2026-12-01      since another day
import fs from "node:fs";

const window = {};
new Function("window", fs.readFileSync(new URL("../current/facts.js", import.meta.url), "utf8"))(window);
const facts = window.FACTS;
const since = new Date(process.argv[2] ?? facts.checked.models);
if (Number.isNaN(+since)) { console.error("Write the day like this: 2026-12-01"); process.exit(1); }

const failed = [];
const get = async (url) => {
  try {
    const response = await fetch(url, { signal: AbortSignal.timeout(20000) });
    if (!response.ok) throw new Error(`status ${response.status}`);
    return await response.json();
  } catch (error) { failed.push(`${url.split("?")[0]} (${error.message})`); return null; }
};

const number = (tag) => tag.replace(/^v/, "");
const tools = [...facts.runtimes, ...facts.harnesses].map(async ({ name, link, version }) => {
  if (!link.startsWith("https://github.com/")) return `  look yourself   ${name}: ${link}`;
  const releases = await get(`https://api.github.com/repos/${link.slice(19)}/releases?per_page=30`);
  const finished = (r) => !r.prerelease && /^v?\d+(\.\d+)+$/.test(r.tag_name);
  let latest = releases?.find(finished);
  if (releases && !latest) latest = [await get(`https://api.github.com/repos/${link.slice(19)}/releases/latest`)].find((r) => r && finished(r)); // many test builds
  if (!latest) return releases && `  look yourself   ${name}: ${link}/releases`;
  return number(latest.tag_name) === version ? null : `  ${name}: ${version} -> ${number(latest.tag_name)} (${latest.published_at.slice(0, 10)}) ${latest.html_url}`;
});
const libraries = Object.entries(facts.watch.libraries).map(async ([name, version]) => {
  const info = (await get(`https://pypi.org/pypi/${name}/json`))?.info;
  return info && info.version !== version ? `  ${name}: ${version} -> ${info.version} https://pypi.org/project/${name}/` : null;
});

// Models that write text, are new, and could fit: the 4-bit file must be smaller than the GPU memory of the largest machine.
const room = Math.max(...facts.machines.map((m) => m.limit));
const fields = ["createdAt", "safetensors", "pipeline_tag", "likes"].map((f) => `&expand[]=${f}`).join("");
const describe = (m) => {
  if (new Date(m.createdAt) <= since || (m.pipeline_tag && !/^(text-generation|image-text-to-text|any-to-any)$/.test(m.pipeline_tag))) return null;
  // Some makers give no size there (Mistral). Then the name says it, or nobody does. Never leave such a model out.
  const named = m.id.match(/(\d+(?:\.\d+)?)([BT])\b/), billions = m.safetensors?.total ? m.safetensors.total / 1e9 : named ? named[1] * (named[2] === "T" ? 1000 : 1) : undefined;
  const size = (billions * facts.bits["4-bit"]) / 8;
  if (/GGUF|FP8|NVFP4|AWQ|GPTQ|Int[48]|[48]-?bit|MLX|ExecuTorch|BF16|-Base$/i.test(m.id)) return null; // other files of the same model
  return { likes: m.likes, id: m.id, text: `${m.createdAt.slice(0, 10)}  ${(billions ? `${billions.toFixed(1)}B${m.safetensors?.total ? " " : "?"}` : "size ?").padStart(8)}  ${(!billions ? "" : size > room ? "too big" : `~${size.toFixed(0)} GB`).padEnd(10)}  ${String(m.likes).padStart(5)} likes  https://huggingface.co/${m.id}` };
};
const list = async (query) => ((await get(`https://huggingface.co/api/models?${query}${fields}`)) ?? []).map(describe).filter(Boolean);
const makers = facts.watch.makers.map((name) => list(`author=${name}&sort=createdAt&direction=-1&limit=40`));
const popular = ["text-generation", "image-text-to-text"].map((kind) => list(`pipeline_tag=${kind}&sort=trendingScore&direction=-1&limit=60`));

const [newTools, newLibraries, fromMakers, trending] = await Promise.all([tools, libraries, makers, popular].map((x) => Promise.all(x)));
const show = (title, lines) => console.log(`\n${title}\n${lines.filter(Boolean).join("\n") || "  nothing new"}`);
const known = new Set(fromMakers.flat().map((m) => m.id));
const best = (models, count) => models.sort((a, b) => b.likes - a.likes).slice(0, count).map((m) => `  ${m.text}`);
console.log(`New since ${since.toISOString().slice(0, 10)}. Sizes are for a 4-bit file. Likes show interest, not quality.`);
show("Runtimes and harnesses", newTools);
show("Libraries of the lessons (the lessons pin the tested version: an update is not urgent)", newLibraries);
show("Models from the makers in facts.js, most liked first", best(fromMakers.flat(), 15));
show("Popular models from others (many are changed versions: read the page, Lesson 2)", best(trending.flat().filter((m) => !known.has(m.id)), 10));
console.log(`\nLook yourself: scores https://artificialanalysis.ai/leaderboards/models, prices https://www.runpod.io/pricing and https://openrouter.ai/models\nThen test on your Mac (Lesson 21) and change current/facts.js. The steps are in current/UPDATE.md.`);
if (failed.length) { console.log(`\nNOT CHECKED, no answer:\n  ${failed.join("\n  ")}`); process.exitCode = 1; }
