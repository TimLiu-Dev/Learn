# Local LLM Resources

Checked on 2026-12-28 and 29. These are the best sources for each topic; every lesson links the others that it uses. Detailed findings with evidence labels are in `research/`. Do not edit `research/`: Lessons 23 to 25 use its exact text as test data.

## Knowledge

### Python
- [The Python tutorial](https://docs.python.org/3.11/tutorial/), chapters 3 to 5
  Use for: Lesson 0.

### How models run
- [Exploring LLMs with MLX and the Neural Accelerators in the M5 GPU](https://machinelearning.apple.com/research/exploring-llms-mlx-m5) (Apple)
  Prefill is limited by compute, decode by bandwidth. Use for: Lessons 1 and 14.
- [How To Scale Your Model, inference chapter](https://jax-ml.github.io/scaling-book/inference/)
  The mathematics of prefill, decode and KV cache. Use for: Lessons 13 to 17.
- [Coding the KV cache in LLMs](https://magazine.sebastianraschka.com/p/coding-the-kv-cache-in-llms) and the [architecture gallery](https://sebastianraschka.com/llm-architecture-gallery/) (Sebastian Raschka)
  Readable code and comparisons of current models. Use for: Lessons 12, 13, 15.
- [Zero to Hero](https://karpathy.ai/zero-to-hero.html) (Andrej Karpathy) and [Stanford CS336](https://cs336.stanford.edu)
  Build a language model yourself. Use for: Lesson 12 and deeper study.
- [Making deep learning go brrrr from first principles](https://horace.io/brrr_intro.html) (Horace He)
  Calculation, memory or overhead: what the GPU waits for. Use for: Lesson 17b.
- Papers: [vLLM and PagedAttention](https://arxiv.org/abs/2309.06180), [SGLang](https://arxiv.org/abs/2312.07104), [speculative decoding](https://arxiv.org/abs/2211.17192), [DistServe and goodput](https://arxiv.org/abs/2401.09670)
  Use for: Lessons 14, 16, 17, 47.
- [A visual guide to mixture of experts](https://newsletter.maartengrootendorst.com/p/a-visual-guide-to-mixture-of-experts) and [Looking back at speculative decoding](https://research.google/blog/looking-back-at-speculative-decoding/)
  Pictures for two difficult ideas. Use for: Lessons 15 and 16.
- [Continuous batching](https://huggingface.co/blog/continuous_batching) (Hugging Face)
  From attention to the scheduler. Use for: Lesson 17.

### Tools
- [oMLX](https://github.com/jundot/omlx), [llama.cpp](https://github.com/ggml-org/llama.cpp), [Ollama docs](https://github.com/ollama/ollama/tree/main/docs), [Lemonade](https://github.com/lemonade-sdk/lemonade), [vLLM](https://github.com/vllm-project/vllm)
  Official repositories. Use for: versions, options, limits.
- [AMD: Strix Halo optimization](https://rocm.docs.amd.com/en/latest/reference/system-optimization/rdna3-5.html) and [amd-strix-halo-toolboxes](https://github.com/kyuz0/amd-strix-halo-toolboxes)
  Memory settings and backends for the Z13. Use for: Lesson 4.
- [strix-halo-windows-llm-bench](https://github.com/ihanesman/strix-halo-windows-llm-bench)
  Measurements from one real Z13 with 128 GB and Windows (September 2026). Use for: Lesson 4.
- [oQ quantization](https://github.com/jundot/omlx/blob/main/docs/oQ_Quantization.md) and [llama.cpp quantize](https://github.com/ggml-org/llama.cpp/blob/master/tools/quantize/README.md)
  Use for: Lessons 2 and 6.
- [Open WebUI hardening](https://docs.openwebui.com/getting-started/advanced-topics/hardening/) and [Tailscale Serve](https://tailscale.com/docs/features/tailscale-serve)
  Use your models from other devices without opening them to the internet. Use for: Lesson 5.
- [vLLM on structured outputs](https://docs.vllm.ai/en/latest/features/structured_outputs/) and [tool calling](https://docs.vllm.ai/en/latest/features/tool_calling/)
  What a server guarantees and what not. Use for: Lessons 10 and 11.

### Agents, loops, graphs
- [Building effective agents](https://www.anthropic.com/engineering/building-effective-agents) and [Effective context engineering](https://www.anthropic.com/engineering/effective-context-engineering-for-ai-agents) (Anthropic)
  Use for: Lessons 27, 29, 33.
- [Unrolling the Codex agent loop](https://openai.com/index/unrolling-the-codex-agent-loop/) (OpenAI)
  A real loop, step by step. Use for: Lesson 27.
- [LangGraph docs](https://docs.langchain.com/oss/python/langgraph/graph-api)
  Use for: Lessons 34 and 35.
- [MCP specification 2026-07-28](https://modelcontextprotocol.io/specification/2026-07-28/changelog) and [Agent Skills](https://agentskills.io/specification)
  Use for: Lesson 30.
- [The lethal trifecta](https://simonwillison.net/2025/Jun/16/the-lethal-trifecta/) (Simon Willison) and [Agents Rule of Two](https://ai.meta.com/blog/practical-ai-agent-security/) (Meta)
  Why a good prompt does not stop an injection. Use for: Lesson 31.
- [Demystifying evals for AI agents](https://www.anthropic.com/engineering/demystifying-evals-for-ai-agents) (Anthropic)
  Use for: Lesson 38.
- [Multi-agents: what's actually working](https://cognition.ai/blog/multi-agents-working) (Cognition) and [Towards a science of scaling agent systems](https://arxiv.org/abs/2512.08296)
  When more agents help and when they hurt. Use for: Lesson 36.

### Search, training, serving
- [Contextual retrieval](https://www.anthropic.com/engineering/contextual-retrieval) (Anthropic) and [the RRF paper](https://cormack.uwaterloo.ca/cormacksigir09-rrf.pdf)
  Use for: Lessons 23 and 24.
- [LoRA Without Regret](https://thinkingmachines.ai/blog/lora/) and [mlx-lm LoRA](https://github.com/ml-explore/mlx-lm/blob/main/mlx_lm/LORA.md)
  Use for: Lesson 42.
- [Google SRE Workbook: alerting on SLOs](https://sre.google/workbook/alerting-on-slos/) and [handling overload](https://sre.google/sre-book/handling-overload/)
  Use for: Lessons 46 and 50.
- [guidellm](https://github.com/vllm-project/guidellm), [Kubernetes probes](https://kubernetes.io/docs/tasks/configure-pod-container/configure-liveness-readiness-startup-probes/), [secure use of GitHub Actions](https://docs.github.com/en/actions/reference/security/secure-use)
  Use for: Lessons 47, 48 and 49.
- [Introducing Non-Abstract Large System Design](https://sre.google/workbook/non-abstract-design/) (Google SRE Workbook)
  A design with numbers, step by step. Use for: Lesson 51b.
- [vLLM: parallelism and scaling](https://docs.vllm.ai/en/latest/serving/parallelism_scaling/)
  Use for: Lesson 47b.
- [Making retries safe with idempotent APIs](https://aws.amazon.com/builders-library/making-retries-safe-with-idempotent-APIs/) (Amazon) and [Design docs at Google](https://www.industrialempathy.com/posts/design-docs-at-google/)
  Use for: Lesson 52.

### Quality and jobs
- [Artificial Analysis](https://artificialanalysis.ai/leaderboards/models)
  Independent scores of hosted models. They do not test 4-bit files. Use for: Lessons 18 and 21.
- [AI Engineering](https://github.com/chiphuyen/aie-book) (Chip Huyen) and [Hamel Husain on evals](https://hamel.dev)
  Use for: Lessons 19, 20, 38.
- [AI Engineering Field Guide](https://github.com/alexeygrigorev/ai-engineering-field-guide)
  9,760 job posts analysed, and a collection of interview reports. Use for: Lessons 34 and 53.

## Wisdom (Communities)
- [llama.cpp discussions](https://github.com/ggml-org/llama.cpp/discussions) and [MLX discussions](https://github.com/ml-explore/mlx/discussions)
  The authors answer here. Use for: technical questions with a reproducible example.
- [r/LocalLLaMA](https://www.reddit.com/r/LocalLLaMA/)
  The largest forum. Good for hints and for showing Project 1, weak as proof. We could not open it automatically.
- [GPU MODE](https://www.gpumode.com)
  Lectures and a community about GPUs and serving. Use for: Stage 3.
- [Strix Halo Wiki](https://strixhalo.wiki)
  Owners of the same chip as the Z13. Use for: Lesson 4.

## Gaps
- Only one owner published measurements from a real Z13 (see Tools). Most AMD numbers come from desktop machines with more power.
- No independent quality tests of the 4-bit files that we run.
- No speed data for current models on an iPad.
