# Resources: AI Engineer and Coding Agents

Checked on 2026-12-24. Each lesson names the one source to read next.

## Knowledge

### Building with models
- [Building effective agents](https://www.anthropic.com/research/building-effective-agents), Anthropic. Workflow or agent, and why simple is better. Use for: 0008, 0025, 0046.
- [Claude API: Messages](https://platform.claude.com/docs/en/api/messages), [tool use](https://platform.claude.com/docs/en/agents-and-tools/tool-use/overview), [structured outputs](https://platform.claude.com/docs/en/build-with-claude/structured-outputs), [prompt caching](https://platform.claude.com/docs/en/build-with-claude/prompt-caching), [vision](https://platform.claude.com/docs/en/build-with-claude/vision). Use for: exact fields and limits.
- [Python tutorial](https://docs.python.org/3/tutorial/) and [asyncio](https://docs.python.org/3/library/asyncio-task.html). Use for: 0002, 0005.
- [Lost in the Middle](https://arxiv.org/abs/2307.03172), Liu et al. Why a long context is not automatically a good one. Use for: 0003.

### Documents and search
- [pgvector](https://github.com/pgvector/pgvector). Vector search in PostgreSQL. Use for: 0010.
- [HNSW](https://arxiv.org/abs/1603.09320), Malkov and Yashunin. Use for: 0010.
- [Reciprocal Rank Fusion](https://cormack.uwaterloo.ca/cormacksigir09-rrf.pdf), Cormack et al. Two pages. Use for: 0011.
- [Cross-encoders](https://sbert.net/docs/cross_encoder/usage/usage.html), Sentence Transformers. Use for: 0011.

### Evals
- [Demystifying evals for AI agents](https://www.anthropic.com/research/demystifying-evals-for-ai-agents), Anthropic. Use for: 0013, 0036, 0040.
- [Evals FAQ](https://hamel.dev/blog/posts/evals-faq/) and [Model judges](https://hamel.dev/blog/posts/llm-judge/), Hamel Husain. Use for: 0013, 0014.
- [Judging LLM-as-a-Judge](https://arxiv.org/abs/2306.05685), Zheng et al. Use for: 0014.
- [Why OpenAI stopped using SWE-bench Verified](https://openai.com/index/why-we-no-longer-evaluate-swe-bench-verified/), [SWE-bench Pro](https://arxiv.org/abs/2509.16941), [Terminal-Bench](https://www.tbench.ai/). Use for: 0040.

### Security and operation
- [The lethal trifecta](https://simonwillison.net/2025/Jun/16/the-lethal-trifecta/), Simon Willison. Use for: 0016.
- [OWASP Top 10 for LLM applications](https://genai.owasp.org/llm-top-10/). Use for: 0016.
- [OpenTelemetry for generative AI](https://github.com/open-telemetry/semantic-conventions-genai). Still changing. Use for: 0017.
- [vLLM](https://docs.vllm.ai/en/latest/) and [PagedAttention](https://arxiv.org/abs/2309.06180), Kwon et al. Use for: 0023.
- [Cloud Run](https://docs.cloud.google.com/run/docs/container-contract), Google. What a platform expects from a container. Use for: 0019.

### Training
- [LoRA](https://arxiv.org/abs/2106.09685), Hu et al. Use for: 0020, 0022.
- [PyTorch: optimizing model parameters](https://docs.pytorch.org/tutorials/beginner/basics/optimization_tutorial.html). The training loop. Use for: 0021.
- [MLX LM: LoRA](https://github.com/ml-explore/mlx-lm/blob/main/mlx_lm/LORA.md). Fine-tuning on a Mac. Use for: 0022.
- [PEFT](https://huggingface.co/docs/peft/index) and [TRL](https://huggingface.co/docs/trl/index), Hugging Face. The same on NVIDIA cards. Use for: 0022.

### Coding agents
- [Effective context engineering](https://www.anthropic.com/research/effective-context-engineering-for-ai-agents), [Writing tools for agents](https://www.anthropic.com/research/writing-tools-for-agents), [Sandboxing](https://www.anthropic.com/research/claude-code-sandboxing), [A multi-agent research system](https://www.anthropic.com/research/multi-agent-research-system), Anthropic. Use for: 0028 to 0041.
- [SWE-agent](https://arxiv.org/abs/2405.15793), Yang et al. How the design of tools changes the result. Use for: 0028.
- [Repository map](https://aider.chat/docs/repomap.html), Aider. Use for: 0030.
- [Tree-sitter](https://tree-sitter.github.io/tree-sitter/) and its [Kotlin grammar](https://github.com/fwcd/tree-sitter-kotlin). Use for: 0029.
- [Agent Skills](https://agentskills.io/) and [Model Context Protocol, 2026-07-28](https://modelcontextprotocol.io/specification/2026-07-28/changelog). Use for: 0037, 0038.
- [Large Language Monkeys](https://arxiv.org/abs/2407.21787), Brown et al. Many attempts and a check. Use for: 0043.
- [Temporal: workflows](https://docs.temporal.io/workflows). Use for: 0044.
- [UI Automator](https://developer.android.com/training/testing/other-components/ui-automator) and [Compose testing](https://developer.android.com/develop/ui/compose/testing). Use for: 0045.

## Wisdom (Communities)
- [Latent Space](https://www.latent.space/). Podcast and community for AI engineers. Use for: trends, and how teams really work.
- [AI Engineer](https://www.ai.engineer/). Conferences with free recordings. Use for: talks about real systems.
- [r/LocalLLaMA](https://www.reddit.com/r/LocalLLaMA/). Use for: local models and hardware. Check claims yourself.
- [OpenHands](https://github.com/All-Hands-AI/OpenHands). An open coding agent. Use for: reading a large harness and making a first contribution.
- Local meetups for Android and AI. Use for: practising your demo with people.

## Gaps
- No strong public data about hiring for mid-level AI engineers. The numbers in lesson 0001 come from one author's count.
- No good public benchmark for Android coding agents was found.
