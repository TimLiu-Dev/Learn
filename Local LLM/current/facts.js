// Everything in this course that goes out of date. Change it here and every page follows.
// How to do it: UPDATE.md in this folder. What is new: node tools/whats-new.mjs
//
// The rule: "what to use now" lives here. What the lessons measured stays in the lessons, with its date.
// Texts may contain HTML.
window.FACTS = {
  // The day on which each part was last checked. After 30 days the pages warn.
  checked: { models: "2026-12-29", otherModels: "2026-12-29", runtimes: "2026-12-29", harnesses: "2026-12-29", prices: "2026-12-28", machines: "2026-12-29" },

  // Which model has which job today. The names are keys of `models` below.
  roles: { main: "mistral-5-nano", free: "muse-glimmer-1.5", fast: "qwen4-35b" },

  // The model that the lessons were measured with. Change it only after repeating the measurements.
  measuredWith: { model: "qwen4-35b", runtime: "oMLX 0.8.7", when: "December 2026" },

  // stored = billions of parameters in the file, with lookup tables and MTP. active = billions read for one token.
  // file = the name on your own server, if you have it. measured = tokens/s on your Mac without speculative decoding.
  // A replaced model gets  old: true  and stays: Lesson 1 and the calculator still use it.
  models: {
    "mistral-5-nano": { name: "Mistral 5 Nano Preview", link: "https://huggingface.co/mistralai/NemoChonk-Nano-95B-A7B-Preview", about: "NemoChonk 95B-A7B, 17 Dec 2026", file: "NemoChonk-Nano-95B-A7B-Preview-oQ4e-mtp",
      stored: 95.2, active: 6.7, moe: true, type: "experts", size: "58 GB", score: "33.8%", measured: { "4-bit": 73.5 },
      licence: "Custom. Separate licence above $1 billion revenue, or if you sell access to the model", use: "<strong>Agents, code, chat</strong>" },
    "muse-glimmer-1.5": { name: "Muse Glimmer 1.5 30B", link: "https://huggingface.co/meta-models/Muse-Glimmer-1.5-30B", about: "Meta, 18 Dec 2026",
      stored: 29.8, active: 29.8, type: "dense", size: "16 to 21 GB", score: "34.8%", licence: "Apache-2.0", use: "<strong>The same, with a free licence.</strong> Also pictures" },
    "qwen4-35b": { name: "Qwen4-35B-A3B", link: "https://huggingface.co/Qwen/Qwen4-35B-A3B", about: "4 Dec 2026", file: "Qwen4-35B-A3B-oQ8e-mtp",
      stored: 56.8, active: 3, moe: true, type: "experts", size: "35 GB", score: "21.7%", measured: { "8-bit": 116.7 }, licence: "Apache-2.0", use: "<strong>Fast helper</strong>, short tasks",
      note: "The name says 35B, but the file also holds a 20B lookup table and a 2B MTP part." },
    "qwen3.8-flash-next": { name: "Qwen3.8-Flash-Next", link: "https://huggingface.co/Qwen/Qwen3.8-Flash-Next", about: "125B-A6B, Aug 2026", file: "Qwen3.8-Flash-Next-oQ4h-mtp",
      stored: 180, active: 6, moe: true, type: "experts", size: "108 GB", score: "24.2%", speed: "91 (4-bit), with speculative decoding", licence: "Qwen Community. Separate licence for AI coding or office products",
      use: "It runs only because oMLX leaves a lookup table on the SSD. No clear reason to prefer it",
      note: "A 51B lookup table is part of the file. oMLX can leave it on the SSD, so the model also runs when the calculator says no." },
    "inkling-2-mini": { name: "Inkling 2 Mini", link: "https://huggingface.co/thinkingmachines/Inkling-2-Mini", about: "Thinking Machines, Nov 2026", file: "Inkling-2-Mini-oQ4e-mtp",
      type: "experts, looped", size: "17 to 20 GB", score: "5.6%", measured: { "4-bit": 84.7 }, licence: "Apache-2.0", use: "Small and quick, weak as an agent" },
    "gemma-4-31b": { name: "Gemma 4 31B", link: "https://huggingface.co/google/gemma-4-31B-it", about: "Google", file: "gemma-4-31b-it-8bit",
      stored: 31.3, active: 31.3, type: "dense", size: "18 GB", score: "0%", measured: { "8-bit": 14.8 }, licence: "Apache-2.0", use: "Baseline from older guides. Newer models replaced it for agents" },
    "gpt-oss-120b": { name: "gpt-oss-120b", link: "https://huggingface.co/openai/gpt-oss-120b", about: "OpenAI",
      type: "experts", size: "63 GB", score: "0%", licence: "Apache-2.0", use: "Baseline from older guides, too" },
    "qwen3.8-27b": { name: "Qwen3.8-27B", old: true, stored: 27, active: 27, measured: { "8-bit": 18.1 } },
    "glm-5.3-flash": { name: "GLM-5.3-Flash 320B-A18B", old: true, stored: 320, active: 18, moe: true },
  },
  scoreName: "Terminal-Bench 4.1",
  tooBig: "DeepSeek V4.1, GLM-5.4, Kimi K3, MiniMax M3, Hy4",

  // Your computers. A new one is one more line. limit = GB that the GPU may use.
  machines: [
    { id: "mac", name: "MacBook Pro M5 Max, 40-core GPU, 128 GB", bandwidth: 614, limit: 115.4, limitText: "GPU limit measured on this Mac" },
    { id: "z13", name: "ROG Flow Z13, Ryzen AI Max+ 395, 128 GB", bandwidth: 256, limit: 96, limitText: "largest dedicated graphics memory in Windows. Reports about big models disagree: test it, see Lesson 4" },
  ],
  bits: { "4-bit": 4.7, "6-bit": 6.6, "8-bit": 8.5, "16-bit": 16 }, // real bits per number of each kind of file

  // The short table on the master plan. `role` fills in the model.
  today: [
    { question: "Runtime on the Mac", answer: "<strong>oMLX</strong>", why: "It keeps the prompt cache on the SSD, serves several models, and speaks the OpenAI and Anthropic APIs. Ollama is the simple alternative." },
    { question: "Runtime on the Z13", answer: "<strong>Lemonade</strong> or <strong>llama.cpp</strong> with Vulkan", why: "oMLX runs only on Apple chips. Test ROCm too when you send long prompts." },
    { question: "Main model for agents and code", role: "main", why: "Among the best tested models that fit your Mac, and fast. It is a preview with its own licence." },
    { question: "The same, with a free licence", role: "free", why: "Equal in tests, Apache-2.0, but dense, so it writes more slowly." },
    { question: "Fast helper", role: "fast", why: "The fastest model of your measurements. Weaker on long agent tasks." },
    { question: "Harness", answer: "<strong>Pi</strong> to learn, <strong>OpenCode</strong> for daily work", why: "Pi sends about 1,300 tokens before you type, OpenCode about 7,200. No harness is best with every model." },
    { question: "Graphs", answer: "Plain Python first, then <strong>LangGraph</strong>", why: "A loop is often enough. You will know when it is not." },
    { question: "iPad", answer: "A window to your Mac through <strong>Tailscale</strong>", why: "Only small models fit on the iPad itself." },
  ],

  otherModels: [
    { job: "Speech to text", pick: '<a href="https://huggingface.co/CohereLabs/cohere-transcribe-2.0">Cohere Transcribe 2.0</a>, Apache-2.0', evidence: 'Good: 2.29% wrong words, Whisper Large v3 Turbo 4.48% (<a href="https://artificialanalysis.ai/speech-to-text">test</a>)' },
    { job: "Text to speech", pick: 'Kokoro 82M or <a href="https://huggingface.co/gradium/phonon-31m-en">Phonon 31M</a> (English), Apache-2.0', evidence: 'Good (<a href="https://artificialanalysis.ai/text-to-speech/leaderboard">listening test</a>)' },
    { job: "Embeddings", pick: '<a href="https://huggingface.co/google/embeddinggemma-2">EmbeddingGemma 2</a> or <a href="https://huggingface.co/Qwen/Qwen3-Embedding-8B">Qwen3-Embedding</a>, Apache-2.0', evidence: "Weak: numbers from the makers only. Test on your documents (Lesson 23)" },
    { job: "Reranking", pick: "Qwen3-Reranker 0.6B or 4B, Apache-2.0", evidence: "Weak: common, but nobody showed that it is the best" },
    { job: "On the iPad", pick: '<a href="https://huggingface.co/Nanbeige/Nanbeige4.3-3B-GGUF">Nanbeige4.3-3B</a> for text, Gemma 4 E2B or E4B for pictures and sound', evidence: "Moderate for quality. No speed data for the iPad" },
  ],

  runtimes: [
    { name: "oMLX", link: "https://github.com/jundot/omlx", version: "0.8.9", yours: "0.8.7", when: "You work with agents on a Mac", know: "Your Homebrew build has no native kernels, so some models are slower. See below" },
    { name: "Ollama", link: "https://github.com/ollama/ollama", version: "0.40.26", when: "You want the simplest start, on any system", know: "Uses MLX on Macs since 0.40. The local server has no password" },
    { name: "LM Studio", link: "https://lmstudio.ai/changelog", version: "0.4.32", when: "You want a good app with buttons", know: "Free, but not open source" },
    { name: "llama.cpp", link: "https://github.com/ggml-org/llama.cpp", version: "1.2.0", when: "You need one tool for Mac, Windows and Linux", know: "<code>llama serve -hf NAME</code> starts a server with a chat page" },
    { name: "Lemonade", link: "https://github.com/lemonade-sdk/lemonade", version: "2026.52.0", when: "You use the Z13", know: "Manages Vulkan, ROCm and the NPU behind one address" },
    { name: "vLLM", link: "https://github.com/vllm-project/vllm", version: "0.36.0", when: "You serve many users on datacentre GPUs", know: 'The name that employers use most. <a href="https://github.com/sgl-project/sglang">SGLang</a> is the main alternative' },
  ],

  harnesses: [
    { name: "Pi", link: "https://github.com/earendil-works/pi", version: "1.12.0", yours: "0.80.6", tokens: "1,300", know: "Four tools and readable code. Best for learning" },
    { name: "OpenCode", link: "https://github.com/anomalyco/opencode", version: "2.7.0", yours: "1.17.11", tokens: "7,200", know: "Complete tool for daily work. Version 2 has a new config format" },
    { name: "Claude Code", link: "https://github.com/anthropics/claude-code", version: "2.1.358", tokens: "9,400", know: "Works with a local server, but Anthropic does not support this. Set the context size yourself" },
  ],
  harnessEvidence: 'Which harness is best with a local model? It depends on the model. In <a href="https://github.com/redhat-et/coding_agent_bench">Red Hat\'s tests</a>, Pi beat OpenCode with Qwen3.6-35B (65% to 55%), and OpenCode beat Pi with Qwen3.8-27B (94% to 63%). A <a href="https://arxiv.org/abs/2610.04433">larger study that repeated its runs</a> found no constant winner. You will test this yourself in Lesson 28.',

  // Dollars. The calculators of Lessons 47 and 51 use them. hosted = per million tokens. gpus = per hour.
  prices: {
    mac: 5100,
    hosted: { read: 0.06, written: 0.36 },
    gpus: [
      { name: "L4, 24 GB", memory: 24, bandwidth: 300, price: 0.69 },
      { name: "L40S, 48 GB", memory: 48, bandwidth: 864, price: 1.09 },
      { name: "RTX PRO 6000, 96 GB", memory: 96, bandwidth: 1597, price: 2.69 },
      { name: "H100 SXM, 80 GB", memory: 80, bandwidth: 3000, price: 4.39 },
    ],
    monthly: 2, // position in gpus of the one that Lesson 51 rents for a month. The first is 0
  },

  // Only for tools/whats-new.mjs. Makers on Hugging Face, and libraries (PyPI) with the version that the course was tested with.
  watch: {
    makers: ["Qwen", "mistralai", "meta-models", "google", "openai", "thinkingmachines", "zai-org", "deepseek-ai", "moonshotai", "MiniMaxAI", "Nanbeige", "nvidia", "microsoft"],
    libraries: { langgraph: "1.3.6", mcp: "2.4.1", "mlx-lm": "0.32.2", vllm: "0.36.0", sglang: "1.0.1", guidellm: "0.9.0" },
  },

  // Newest first. One line for every decision, with the reason.
  history: [
    { date: "2026-12-29", change: "First set: Mistral 5 Nano as the main model, Muse Glimmer 1.5 as the free one, Qwen4 as the fast helper.", why: "Best Terminal-Bench scores among models that fit the Mac, and speeds measured on it." },
  ],
};
