# Research: jobs, fine-tuning, inference theory, evals, security, sources (local LLM course)

Checked 2026-12-28. Tags: **[primary]** = official docs, repo, paper or the employer's own posting; **[independent]** = third party with its own test or data; **[weak]** = search snippet or a claim I did not open. Versions move weekly: re-check before publishing a lesson.

## 1. Jobs

### How the sample was made (read this first)
- I downloaded 17,477 open posts from public Greenhouse, Lever and Ashby APIs of 99 employers (example endpoint: https://boards-api.greenhouse.io/v1/boards/togetherai/jobs?content=true). [primary]
- **Hand-picked sample: 30 posts, 25 employers.** I read the role text of each. Newest "posted" date 2026-12-21, oldest 2026-07-09. I read 32 and dropped 2 whose titles misled (a Figma "AI Engineer" that is a finance-systems job, and a Roblox "AI Platform" job that is a feature store).
- **Wider keyword sample: 133 posts, 57 employers**, chosen by title, at most 6 per employer. Counted by regex, NOT read. No date limit, so some are old posts still open.
- **Limits.** Both samples are small and not random. They lean to venture-backed AI firms, the US and London, and exclude employers on Workday or iCIMS (banks, hospitals, government contractors, Red Hat, NVIDIA). Those are where on-prem work is common, so on-prem is probably under-counted. With n=30, a count of 15 has a 95% interval of about 33% to 67%; treat gaps of less than ~8 posts as noise.
- Regex counts a mention, not a requirement. "Agents" is inflated by company blurbs. The hand-picked mix (11 AI engineer / 11 inference / 8 platform) sets the totals, so read the group columns, not only the total.

### Tally
Columns: hand sample total, then AI/applied (11), inference (11), platform/on-prem/deployed (8), then the wider keyword sample.

| Skill mentioned | Hand sample | AI (11) | Inference (11) | Platform (8) | Wider sample |
|---|---|---|---|---|---|
| Agents/tool calling | 20/30 | 10 | 3 | 7 | 89/133 (66%) |
| Python | 18/30 | 8 | 4 | 6 | 84/133 (63%) |
| Benchmarks/profiling | 17/30 | 5 | 8 | 4 | 51/133 (38%) |
| Observability/tracing | 15/30 | 6 | 5 | 4 | 70/133 (52%) |
| Evals | 13/30 | 8 | 1 | 4 | 60/133 (45%) |
| vLLM | 10/30 | 0 | 7 | 3 | 26/133 (19%) |
| Guardrails/security/governance | 9/30 | 4 | 0 | 5 | 45/133 (33%) |
| Fine-tuning/post-training | 9/30 | 2 | 5 | 2 | 43/133 (32%) |
| AWS/GCP/Azure | 9/30 | 4 | 0 | 5 | 35/133 (26%) |
| RAG/retrieval | 8/30 | 5 | 1 | 2 | 35/133 (26%) |
| Kubernetes | 8/30 | 2 | 2 | 4 | 42/133 (31%) |
| Coding agents in daily work | 8/30 | 6 | 2 | 0 | 26/133 (19%) |
| CUDA/GPU kernels | 8/30 | 0 | 7 | 1 | 21/133 (15%) |
| TypeScript/JavaScript | 7/30 | 5 | 0 | 2 | 27/133 (20%) |
| SGLang | 7/30 | 0 | 6 | 1 | 19/133 (14%) |
| PyTorch | 7/30 | 1 | 5 | 1 | 28/133 (21%) |
| Open-source contributions | 7/30 | 0 | 6 | 1 | 21/133 (15%) |
| KV/prefix cache | 7/30 | 0 | 5 | 2 | 20/133 (15%) |
| Docker/containers | 7/30 | 2 | 3 | 2 | 30/133 (22%) |
| Go | 6/30 | 1 | 2 | 3 | 28/133 (21%) |
| TensorRT-LLM | 5/30 | 0 | 4 | 1 | 13/133 (9%) |
| Quantization | 5/30 | 0 | 4 | 1 | 16/133 (12%) |
| CI/CD | 5/30 | 1 | 1 | 3 | 22/133 (16%) |
| TTFT/latency metrics | 4/30 | 0 | 3 | 1 | 5/133 (3%) |
| Speculative decoding | 4/30 | 0 | 3 | 1 | 11/133 (8%) |
| Rust | 4/30 | 0 | 2 | 2 | 16/133 (12%) |
| Prefill/decode disagg | 4/30 | 0 | 2 | 2 | 13/133 (9%) |
| LLM-as-judge | 4/30 | 3 | 0 | 1 | 16/133 (12%) |
| C/C++ | 4/30 | 0 | 1 | 3 | 17/133 (12%) |
| Air-gapped/on-prem/private deploy | 4/30 | 0 | 1 | 3 | 12/133 (9%) |
| Ollama | 3/30 | 0 | 1 | 2 | 1/133 (0%) |
| MCP | 3/30 | 1 | 0 | 2 | 22/133 (16%) |
| LangChain/LangGraph | 3/30 | 1 | 0 | 2 | 10/133 (7%) |
| Dynamo | 3/30 | 0 | 2 | 1 | 6/133 (4%) |
| Batching | 3/30 | 0 | 2 | 1 | 15/133 (11%) |
| SQL | 2/30 | 2 | 0 | 0 | 6/133 (4%) |
| KServe/Ray Serve | 2/30 | 0 | 1 | 1 | 3/133 (2%) |
| Terraform/IaC | 1/30 | 0 | 0 | 1 | 12/133 (9%) |
| MLX | 1/30 | 0 | 1 | 0 | 0/133 (0%) |
| LangGraph only | 1/30 | 0 | 0 | 1 | 3/133 (2%) |
| llama.cpp/GGUF | 0/30 | 0 | 0 | 0 | 1/133 (0%) |

Hand corrections to the regex: the PhysicsX "Ollama" hit is a *negative* mention (below); one Ollama hit is Ollama's own post; the Modal "fine-tuning" hit is a company blurb; the LangChain hit is LangChain's own post.

### What the numbers say
1. **Python, agents, benchmarking/profiling, observability and evals** are the shared core. Evals: 8 of 11 AI posts, 4 of 8 platform, only 1 of 11 inference. Inference posts say "benchmark" instead (8 of 11).
2. **vLLM (10/30) and SGLang (7/30) are the engine names employers use**, almost all in inference and platform posts. None of the 11 AI-engineer posts names vLLM.
3. **llama.cpp/GGUF 0/30, MLX 1/30, Ollama 3/30.** Across all 17,477 posts: llama.cpp or GGUF in 4, MLX in 2, Ollama in 11 (7 of them Ollama's own jobs), against vLLM in 181 and SGLang in 107.
4. PhysicsX, "Platform Engineer - Self Hosting LLMs", says it outright: *"Your experience goes materially beyond local model runners or demonstrations; tools such as Ollama are not a substitute for production serving ownership."* https://job-boards.eu.greenhouse.io/physicsx/jobs/5025659101 (2026-11-03) [primary]
5. **LangGraph by name: 1/30, 3/133.** Employers ask for the ideas (tool calling, durable state, resumable runs, human approval, tracing). Teach LangGraph as one tool, not the goal. MCP: 3/30, 22/133.
6. **Fine-tuning** is mentioned in 9/30 and 43/133, but mostly as one option next to prompting and RAG, or as "work with the post-training team".
7. **Kubernetes** 8/30, 42/133; it matters most for platform posts (4 of 8).
8. Working with coding agents is now written into 8/30 posts (6 of 11 AI posts).

### Years asked
- Hand sample: 15 of 30 state a number. 8 ask 2+ or 3+, 1 asks 4+, 6 ask 5+ to 8+. The other 15 state none, but some say "significant experience" or are Staff level.
- Wider sample, highest number in the post (rough): 16 posts at 2-3 years, 7 at 4, 56 at 5 or more, 54 none.
- Years are nearly always *software engineering* years. The user's Android years may count for some posts; none of these posts says so.
- Baseten "Software Engineer - Inference Platform": *"Prior ML or LLM experience isn't required, though experience with model serving or inference systems is a plus"*, 3+ years of distributed systems. https://jobs.ashbyhq.com/baseten/14c4a663-0b1f-4c11-93ff-1359741ee456 [primary]

### Closest fits for a junior developer with a portfolio (all primary)
- Perplexity, MTS AI Products (Early Career), 1+ years: *"Real evidence of building: production work you understand in depth, shipped side projects with actual users, meaningful open-source contributions..."* and *"A public track record we can read, such as GitHub, a technical blog, or a demo we can try."* https://jobs.ashbyhq.com/Perplexity/daa9120e-94ff-46e0-b4bd-4d2d290cb409 (2026-09-23)
- Notion, Software Engineer, Early Career (AI): lists evals, monitoring, guardrails, latency and cost. https://jobs.ashbyhq.com/notion/85947779-6b87-466a-98bc-30a640448c28 (2026-07-06)
- GitLab, *Intermediate* Backend Engineer (Python), AI Platform: Evaluations. Asks for LLM-as-judge, repeated runs, confidence, contamination, containers; Harbor is "a plus". https://job-boards.greenhouse.io/gitlab/jobs/8973357002 (2026-12-18)
- Together AI, (Senior/Junior) AI Inference Reliability Engineer; the text reads senior despite the title. https://job-boards.greenhouse.io/togetherai/jobs/5268939007 (2026-10-27)
- Ollama, Software Engineer, Runtime: names MLX, Metal, quantization; Go and C/C++. https://jobs.ashbyhq.com/ollama/b319f499-6e04-4718-942e-f4a956c1cc08 (2026-07-09)
- Palantir, Full Stack SWE, Sovereign AI Platform: 2+ years frontend. https://jobs.lever.co/palantir/8ed92b23-7e85-4659-84fb-87229d35632c (2026-12-14)

### What a portfolio must show (drawn from the posts)
| Evidence | Post that asks for it |
|---|---|
| A serving story: "the serving architecture you operated, the bottlenecks you found, the changes you made and the measured effect" | PhysicsX (link above) |
| Golden sets, judge rubrics, pass thresholds, CI gate; "we reviewed a bunch of outputs and they looked good" is "not evaluation" | Supabase https://jobs.ashbyhq.com/supabase/3b5d54ca-741b-45ac-bd3f-31605a0d3541 |
| Judges calibrated against human labels, results with confidence intervals | Glean https://job-boards.greenhouse.io/gleanwork/jobs/4746908005 |
| Reproducible harness: TTFT, TPOT, p95/p99, GPU memory, cost per token | Nebius https://careers.nebius.com/?gh_jid=5012275101 |
| Agent harness: tool failures, resumable long tasks, traces, evals from real tasks | Unify https://jobs.ashbyhq.com/unify/cf6a04a0-dd94-4345-aef2-168f38b50ae1 |
| Can explain "compute-bound prefill, and memory-bound decode" | Cohere FDE Inference https://jobs.ashbyhq.com/cohere/8df498e9-aba8-487f-80ba-362b492bad09 |
| Merged PRs to vLLM/SGLang/KServe (7/30 list as a plus) or widely read posts on inference | Inferact https://jobs.ashbyhq.com/inferact/ef7198da-ad0a-4c02-963f-6250a15e3534 |

**My recommendation (judgment, not a source):** build the capstone on an OpenAI-compatible API so the engine can be swapped. Develop on the Mac, then run the *same* service on vLLM + Kubernetes with Prometheus metrics, load tests, an eval gate in CI, failure drills and a short write-up. One short cloud NVIDIA GPU run would close the gap that a Mac-only project leaves. A portfolio does not replace "operated in production", which many posts ask for; say this to the learner.

### The 30 posts
Group: A = AI/applied, I = inference, P = platform/on-prem/deployed.

| # | Group | Company | Title | Location | Posted | Years stated |
|---|---|---|---|---|---|---|
| 1 | A | baseten | [AI Engineer](https://jobs.ashbyhq.com/baseten/64181d8a-960d-4aa4-8d98-3cb22b1e0616) | San Francisco | 2026-09-10 | 3+ |
| 2 | A | stripe | [AI Engineer](https://stripe.com/jobs/search?gh_jid=8144196) | Chicago | 2026-10-07 | 4+ |
| 3 | A | unify | [Applied AI Engineer](https://jobs.ashbyhq.com/unify/cf6a04a0-dd94-4345-aef2-168f38b50ae1) | San Francisco Office | 2026-10-20 | 3+ |
| 4 | A | assemblyai | [Applied AI Engineer](https://job-boards.greenhouse.io/assemblyai/jobs/4752669005) | San Francisco, New York, London | 2026-11-09 | 2+ |
| 5 | A | databricks | [AI Engineer – Forward Deployed Engineering (AI FDE)](https://databricks.com/company/careers/open-positions/job?gh_jid=8410762002) | United States | 2026-12-14 | none stated |
| 6 | A | zscaler | [AI Engineer](https://job-boards.greenhouse.io/zscaler/jobs/5297273007) | Zagreb, HRV | 2026-11-18 | none stated |
| 7 | A | openai | [Applied AI Engineer, Mid-Market Enterprise](https://jobs.ashbyhq.com/openai/1af2996f-046c-466f-bf35-4b13da116af4) | San Francisco | 2026-11-24 | none stated |
| 8 | A | gitlab | [Intermediate Backend Engineer (Python), AI Platform: Evaluations](https://job-boards.greenhouse.io/gitlab/jobs/8973357002) | Remote, Canada; Remote, United States | 2026-12-18 | none stated |
| 9 | A | gleanwork | [AI Engineer - Data and Evals](https://job-boards.greenhouse.io/gleanwork/jobs/4746908005) | San Francisco Bay Area | 2026-10-22 | 5+ |
| 10 | A | cohere | [AI Engineer - Cybersecurity](https://jobs.ashbyhq.com/cohere/6feace09-9785-4f66-92e7-a310dd513cb0) | Prague | 2026-11-27 | 2+ |
| 11 | A | multiverse | [AI Engineer (Security/Infrastructure)](https://jobs.ashbyhq.com/multiverse/d35abad8-d55e-49ed-9a66-a3608d20f76a) | London | 2026-11-17 | none stated |
| 12 | I | baseten | [Software Engineer - Inference Platform](https://jobs.ashbyhq.com/baseten/14c4a663-0b1f-4c11-93ff-1359741ee456) | San Francisco | 2026-10-05 | 3+ |
| 13 | I | modal | [Member of Technical Staff - Inference Runtime](https://jobs.ashbyhq.com/modal/6195f552-ca6f-4540-b7f6-e7e6054e47ad) | San Francisco | 2026-10-05 | none stated |
| 14 | I | sierra | [Software Engineer, Inference](https://jobs.ashbyhq.com/Sierra/b8666a78-fcb1-47bb-ad07-5edb6cd3ad71) | San Francisco, CA | 2026-10-05 | none stated |
| 15 | I | liquid-ai | [Member of Technical Staff -  GPU Inference](https://jobs.ashbyhq.com/liquid-ai/bc1f64c2-d0d0-495b-b70f-edf7bd520dd6) | San Francisco | 2026-11-19 | none stated |
| 16 | I | nebius | [Staff Machine Learning Engineer, LLM Inference Optimization](https://careers.nebius.com/?gh_jid=5012275101) | Amsterdam, Netherlands; Berlin, Germany; Lond | 2026-10-21 | none stated |
| 17 | I | zscaler | [Staff Inference Engineer](https://job-boards.greenhouse.io/zscaler/jobs/5291918007) | Santa Clara, California, USA | 2026-12-21 | 6+ |
| 18 | I | inferact | [Member of Technical Staff, Inference](https://jobs.ashbyhq.com/inferact/ef7198da-ad0a-4c02-963f-6250a15e3534) | Remote | 2026-09-04 | none stated |
| 19 | I | coreweave | [Senior Software Engineer I, Inference – Support / FDE](https://coreweave.com/careers/job?4735211006&board=coreweave&gh_jid=4735211006) | Sunnyvale, CA / Bellevue, WA | 2026-12-09 | 5+ |
| 20 | I | togetherai | [(Senior/Junior AI Inference Reliability Engineer, Compute Infra](https://job-boards.greenhouse.io/togetherai/jobs/5268939007) | San Francisco | 2026-10-27 | none stated |
| 21 | I | ollama | [Software Engineer, Runtime](https://jobs.ashbyhq.com/ollama/b319f499-6e04-4718-942e-f4a956c1cc08) | Palo Alto | 2026-07-09 | none stated |
| 22 | I | openai | [Software Engineer, Model Serving Platform (Performance)](https://jobs.ashbyhq.com/openai/afbb911e-31db-4cfc-959a-87bbe8912f09) | San Francisco | 2026-12-14 | none stated |
| 23 | P | physicsx | [Platform Engineer - Self Hosting LLMs](https://job-boards.eu.greenhouse.io/physicsx/jobs/5025659101) | London | 2026-11-03 | none stated |
| 24 | P | supabase | [AI Platform Engineer](https://jobs.ashbyhq.com/supabase/3b5d54ca-741b-45ac-bd3f-31605a0d3541) | Remote, Global | 2026-07-31 | none stated |
| 25 | P | palantir | [Full Stack Software Engineer - Sovereign AI Platform](https://jobs.lever.co/palantir/8ed92b23-7e85-4659-84fb-87229d35632c) | New York, NY | 2026-12-14 | 2+ (frontend) |
| 26 | P | palantir | [Software Engineer - Edge AI Systems](https://jobs.lever.co/palantir/67110929-adea-41c3-851a-8882e222d9e4) | Seattle, WA | 2026-07-22 | 5+ |
| 27 | P | doordashusa | [Software Engineer, Data and AI Platform](https://job-boards.greenhouse.io/doordashusa/jobs/8192187) | San Francisco, CA; Sunnyvale, CA | 2026-10-13 | 3+ |
| 28 | P | cohere | [Forward Deployed Engineer, Inference](https://jobs.ashbyhq.com/cohere/8df498e9-aba8-487f-80ba-362b492bad09) | United States | 2026-10-28 | 8+ |
| 29 | P | lambda | [Senior Systems Engineer - Enterprise AI Platforms](https://jobs.ashbyhq.com/Lambda/904bd81c-7826-4728-a597-9138cd812c8f) | San Francisco Office (Fremont St) | 2026-10-07 | 6+ |
| 30 | P | langchain | [Deployed Engineer (Federal)](https://jobs.ashbyhq.com/langchain/6eecbcda-d94f-4700-b8c7-ce54cb212290) | Washington DC | 2026-10-09 | 3+ |

Weak extra evidence for on-prem demand (search snippets only, not in the tally): Dice "On-Premise LLM Inference & GPU Systems Engineer" https://www.dice.com/job-detail/df30ae7a-8313-4d56-be4f-2bcd4d1b629a . A ClearanceJobs LLMOps post with vLLM also appeared in search but is now closed (HTTP 410). [weak]

## 2. Fine-tuning locally

### Versions (PyPI / GitHub API, 2026-12-28) [primary]
| Tool | Version | Date | Note |
|---|---|---|---|
| mlx | 0.33.0 | 2026-12-18 | https://pypi.org/project/mlx/ |
| mlx-lm | 0.32.2 | 2026-10-16 | https://pypi.org/project/mlx-lm/ |
| mlx-lm-lora | 5.10.2 | 2026-10-26 | small community project, ~480 stars; repo pushed 2026-12-16. https://github.com/Goekdeniz-Guelmez/mlx-lm-lora |
| mlx-tune | 0.6.0 | 2026-06-23 | no push since June 2026; formerly unsloth-mlx (deprecated). https://github.com/ARahim3/mlx-tune |
| unsloth | 2026.12.17 | 2026-12-28 | https://pypi.org/project/unsloth/ |
| trl / peft / transformers | 1.20.0 / 0.22.0 / 5.27.1 | 2026-12-09 / 11-19 / 12-11 | https://pypi.org/project/trl/ |

### mlx-lm (official) [primary] https://github.com/ml-explore/mlx-lm/blob/main/mlx_lm/LORA.md
```shell
pip install "mlx-lm[train]"
mlx_lm.lora --model <path_or_repo> --train --data <dir_with_train.jsonl> --iters 600
mlx_lm.lora --model <model> --adapter-path adapters --data <dir> --test     # test perplexity
mlx_lm.generate --model <model> --adapter-path adapters --prompt "..."
mlx_lm.fuse --model <model>                                                 # writes fused_model/
```
- `--fine-tune-type` takes `lora` (default), `dora`, `full`. If `--model` is a quantized model, training is QLoRA automatically.
- Data: `train.jsonl`, optional `valid.jsonl`, `test.jsonl`; formats `chat`, `tools`, `completions`, `text`. `--mask-prompt` trains on the completion only.
- Memory controls: `--batch-size` (default 4), `--num-layers` (default 16), `--grad-checkpoint`, `--grad-accumulation-steps`.
- The guide documents no DPO or GRPO trainer.

### DPO / GRPO on a Mac: yes, two routes
1. **Unsloth now trains on Macs officially, through an MLX backend.** `import unsloth` switches to MLX on Apple Silicon. LoRA, QLoRA, full fine-tuning; `SFTTrainer`, `GRPOTrainer`, `DPOTrainer`, `ORPOTrainer`, `KTOTrainer`, `CPOTrainer`; vision. Not yet: `PPOTrainer`, `RewardTrainer`, embedding models. It cannot train a GGUF on MLX. [primary] https://unsloth.ai/docs/get-started/fine-tuning-llms-guide/fine-tune-on-mac
```bash
uv venv unsloth_env --python 3.13 && source unsloth_env/bin/activate && uv pip install unsloth
python -c "import mlx.core as mx; print(mx.default_device())"   # expect Device(gpu, 0)
```
   Many web pages still say Unsloth is CUDA-only. That is out of date.
2. **mlx-lm-lora**: `mlx_lm_lora.train --train-mode dpo|grpo|orpo|...`, custom rewards with `--reward-functions-file`. [primary] https://github.com/Goekdeniz-Guelmez/mlx-lm-lora
```shell
mlx_lm_lora.train --model <m> --train --train-mode dpo --data <d> --beta 0.1 --dpo-cpo-loss-type sigmoid
mlx_lm_lora.train --model <m> --train --train-mode grpo --data <d> --group-size 4 \
  --reward-functions "accuracy_reward,format_reward" --reward-weights "[0.7, 0.3]"
```
   DPO rows: `{"prompt": ..., "chosen": ..., "rejected": ...}`.

### Strix Halo (Ryzen AI Max+ 395)
- Unsloth lists Strix Halo as fully supported on Linux, WSL and Windows, and recommends Linux. On Linux it uses ROCm by default since December. Install: `curl -fsSL https://unsloth.ai/install.sh | sh`. I read this page through a summarising fetch, so re-read before quoting. [primary] https://unsloth.ai/docs/basics/amd

### Getting an adapter into GGUF
| Path | Works for | Source |
|---|---|---|
| Unsloth `model.save_pretrained_gguf("out", tokenizer, quantization_method="q4_k_m")` | Mac and PC; simplest | Unsloth Mac guide above [primary] |
| `mlx_lm.fuse --export-gguf` | **Only** model types `llama`, `mixtral`, `mistral`, fp16. Qwen and Gemma are rejected by the code | https://github.com/ml-explore/mlx-lm/blob/main/mlx_lm/fuse.py [primary] |
| `mlx_lm.fuse --dequantize`, then `convert_hf_to_gguf.py`, then `llama-quantize in.gguf out.gguf Q4_K_M` | My combination of documented steps. **Not tested**; architecture must be known to the converter | fuse.py above; https://github.com/ggml-org/llama.cpp/blob/master/tools/quantize/README.md [primary] |
| llama.cpp `convert_lora_to_gguf.py --base <dir> <peft_dir>` | Adapter only. Expects a **PEFT**-format folder; mlx-lm adapters are not in that format | https://github.com/ggml-org/llama.cpp/blob/master/convert_lora_to_gguf.py [primary] |
- mlx-tune documents that GGUF export from a 4-bit base fails; use an unquantized base or `dequantize=True`. https://github.com/ARahim3/mlx-tune#known-limitations [primary]

### When fine-tuning is worth it
- For: fixed format or tone, a narrow repeated task, making a small model match a big one (distillation). Against: facts that change, or answers that need citations; use RAG. This split is my summary of common practice. CoreWeave's post orders it "prompt optimization, retrieval-augmented generation, and fine-tuning where appropriate" and says to "evaluate the impact of each approach". https://coreweave.com/careers/job?4735211006&board=coreweave&gh_jid=4735211006 [primary]
- Unsloth argues the other way (fine-tuning does add knowledge; combine with RAG). It sells fine-tuning tools, so read it as interested. https://unsloth.ai/docs/get-started/fine-tuning-for-beginners/faq-+-is-fine-tuning-right-for-me [primary, vendor view]
- Rule for the course: no fine-tune without a baseline score on a held-out set, and a check for regressions on general tasks.
- Papers: LoRA https://arxiv.org/abs/2106.09685 ; QLoRA https://arxiv.org/abs/2305.14314 ; DoRA https://arxiv.org/abs/2402.09353 ; DPO https://arxiv.org/abs/2305.18290 ; GRPO comes from DeepSeekMath https://arxiv.org/abs/2402.03300 [primary]

## 3. Inference theory to be able to explain
All arXiv titles and IDs below were checked against the arXiv API. [primary]

| Idea | One-line explanation | Best source |
|---|---|---|
| Prefill vs decode | Prefill reuses weights over many tokens, so compute is the limit. Decode reads all active weights plus KV for each token, so memory bandwidth is the limit. Ceiling at batch 1: tokens/s ≈ bandwidth ÷ bytes read per token (active weights + KV) | "How To Scale Your Model", inference chapter https://jax-ml.github.io/scaling-book/inference/ ; Pope et al. https://arxiv.org/abs/2211.05102 ; roofline survey https://arxiv.org/abs/2402.16363 ; kipply https://kipp.ly/transformer-inference-arithmetic/ |
| MoE on unified memory | Only active experts are read per token, so a big sparse model can decode faster than a smaller dense one | follows from the row above |
| GQA / MQA | Several query heads share one K/V head, so the cache shrinks | https://arxiv.org/abs/2305.13245 ; https://arxiv.org/abs/1911.02150 |
| MLA | Cache a small compressed vector per token, not full K and V | DeepSeek-V2 https://arxiv.org/abs/2405.04434 |
| Hybrid linear attention | Most layers keep a fixed-size state; only a few keep a growing KV cache | Gated DeltaNet https://arxiv.org/abs/2412.06464 ; Kimi Linear https://arxiv.org/abs/2510.26692 |
| Continuous batching | Schedule per token step, so finished requests leave and new ones join | Orca, OSDI 2022 https://www.usenix.org/conference/osdi22/presentation/yu |
| Chunked prefill | Split long prompts so they do not stall running decodes | Sarathi-Serve https://arxiv.org/abs/2403.02310 |
| PagedAttention | KV cache in fixed blocks, like OS paging: "near-zero waste", 2-4x throughput in the paper's tests | vLLM https://arxiv.org/abs/2309.06180 |
| Prefix cache / RadixAttention | Reuse KV of shared prefixes, found through a radix tree | SGLang https://arxiv.org/abs/2312.07104 |
| Speculative decoding | A cheap drafter proposes, the target verifies in one pass. With correct accept/reject the output distribution is unchanged | https://arxiv.org/abs/2211.17192 ; https://arxiv.org/abs/2302.01318 |
| MTP | Extra heads trained to predict several tokens; usable as the drafter | https://arxiv.org/abs/2404.19737 ; DeepSeek-V3 https://arxiv.org/abs/2412.19437 |
| Medusa / EAGLE 1-3 | Draft from the target's own hidden states | https://arxiv.org/abs/2401.10774 ; https://arxiv.org/abs/2401.15077 ; https://arxiv.org/abs/2406.16858 ; https://arxiv.org/abs/2503.01840 |
| DFlash | Block diffusion drafter: a whole block of draft tokens per pass | https://arxiv.org/abs/2602.06036 |
| GPTQ / AWQ | GPTQ: layer-wise quantization with error compensation. AWQ: protect the weights that matter most for activations | https://arxiv.org/abs/2210.17323 ; https://arxiv.org/abs/2306.00978 |
| KV quantization | Store the cache in fewer bits for longer context | KIVI https://arxiv.org/abs/2402.02750 ; KVQuant https://arxiv.org/abs/2401.18079 ; TurboQuant https://arxiv.org/abs/2504.19874 |
| Disaggregated prefill | Prefill and decode on different GPUs, KV sent between them | DistServe https://arxiv.org/abs/2401.09670 ; Splitwise https://arxiv.org/abs/2311.18677 ; Mooncake https://arxiv.org/abs/2407.00079 |
| FlashAttention | Same result, less memory traffic | https://arxiv.org/abs/2205.14135 |
| Goodput | Requests per second that meet the TTFT and TPOT targets, not raw tokens/s | DistServe above |

### KV cache formula, with worked numbers
Standard/GQA, per sequence:
`bytes = 2 × layers × kv_heads × head_dim × tokens × bytes_per_value`
MLA: `bytes = layers × (kv_lora_rank + rope_head_dim) × tokens × bytes_per_value`
Hybrid: count only the full-attention layers in the first formula, then add a fixed state for the linear layers.

My arithmetic at 16-bit, from the models' own config files [primary configs]:
| Model | Config facts | Per token | 32,768 tokens |
|---|---|---|---|
| Qwen3-8B (GQA) https://huggingface.co/Qwen/Qwen3-8B/raw/main/config.json | 36 layers, 8 KV heads, head_dim 128 | 147,456 B (144 KiB) | 4.5 GiB |
| same without GQA (32 KV heads) | illustration | 589,824 B | 18 GiB |
| DeepSeek-V3 (MLA) https://huggingface.co/deepseek-ai/DeepSeek-V3/raw/main/config.json | 61 layers, 512 + 64 | 70,272 B (68.6 KiB) | 2.14 GiB |
| Qwen4-35B-A3B (hybrid) https://huggingface.co/Qwen/Qwen4-35B-A3B/raw/main/config.json | 40 layers, only 10 full attention, 2 KV heads, head_dim 256 | 20,480 B (20 KiB) + fixed state | 0.625 GiB + fixed state |

Lesson point: the old "layers × all heads" formula is wrong for current hybrid models by a large factor. Real engines add overhead; compare with the server log.

### Metrics, exact definitions (vLLM docs) [primary] https://github.com/vllm-project/vllm/blob/main/docs/benchmarking/cli.md
- TTFT: send request to first streamed output. ITL: gap between streamed outputs. TPOT = (end-to-end latency − TTFT) / (output tokens − 1).
- With speculative decoding, one chunk can hold several tokens, so **ITL and TPOT differ**. The docs warn that metric names are not standard across tools.

### Engine support for the new drafters
- llama.cpp `--spec-type` accepts `draft-simple`, `draft-eagle3`, `draft-dflash`, `draft-dflash2`, `draft-dspark`, `draft-lilicorr`, `draft-mtp` and several `ngram-*` types. [primary] https://github.com/ggml-org/llama.cpp/blob/master/docs/speculative.md
```bash
llama-server -m Qwen3-4B.gguf -md Qwen3-4B-DFlash.gguf --spec-type draft-dflash --spec-draft-n-max 15 -fa on --jinja
```

## 4. Evaluation practice

### Golden set and judge
- Start with 20-50 simple tasks drawn from real failures; grow it as effects get smaller. Anthropic, "Demystifying evals for AI agents" https://www.anthropic.com/engineering/demystifying-evals-for-ai-agents [primary for their practice]
- Do error analysis first, then write evals for failures you saw. A 100% pass rate suggests the set is too easy. Hamel Husain and Shreya Shankar https://hamel.dev/blog/posts/evals-faq/ [independent]
- Calibrate a judge against human pass/fail labels and report **true positive and true negative rates**, not raw agreement: if 5% of items fail, a judge that always says "pass" has 95% agreement. https://hamel.dev/blog/posts/llm-judge/ [independent]
- Judge papers: MT-Bench judges https://arxiv.org/abs/2306.05685 ; criteria drift, "Who Validates the Validators?" https://arxiv.org/abs/2404.12272 ; panel of judges https://arxiv.org/abs/2404.18796 ; JudgeBench https://arxiv.org/abs/2410.12784 [primary]
- Split the human labels: some to tune the judge prompt, the rest held out to measure it.

### Error bars
- Evan Miller, "Adding Error Bars to Evals" https://arxiv.org/abs/2411.00640 [primary]: treat questions as a sample, compare two models on the *same* questions, plan sample size.
- My calculation, 95% Wilson interval for an observed 80%:

| n | Interval |
|---|---|
| 30 | 63% - 91% |
| 50 | 67% - 89% |
| 100 | 71% - 87% |
| 200 | 74% - 85% |
| 500 | 76% - 83% |

- Zero failures in n tries still allows a true failure rate up to about 3/n (n=30: 10%).
- Run each task several times; agents vary from run to run.

### Tools against a local endpoint
| Tool | Version (date) | Local use |
|---|---|---|
| lm-evaluation-harness | 0.4.13 (2026-08-31) | base install has no torch; `pip install "lm_eval[api]"` |
| Inspect AI (UK AISI) | 0.3.298 (2026-12-16) | built-in vLLM, SGLang, Ollama; `openai-api/<name>/<model>` for any other |
| promptfoo | 0.128.0 (2026-12-13) | `llama` provider; address only from `LLAMA_BASE_URL` |
| Harbor | 0.32.0 (2026-12-28) | official harness for Terminal-Bench 2.0; old `terminal-bench` package last released 2025-09-26 |
| GuideLLM | 0.9.0 (2026-12-08) | now under vllm-project; recommended by vLLM docs for production tests |

```bash
# lm-eval, chat/completions servers   https://github.com/EleutherAI/lm-evaluation-harness
lm_eval --model local-completions --tasks gsm8k \
  --model_args model=<m>,base_url=http://127.0.0.1:8000/v1/completions,num_concurrent=1,max_retries=3,tokenized_requests=False
# lm-eval, llama-server with log-probabilities
lm_eval --model gguf --model_args base_url=http://127.0.0.1:8080 --tasks hellaswag

# Inspect + mlx-lm   https://inspect.aisi.org.uk/providers.html
mlx_lm.server --model mlx-community/Qwen3-30B-A3B-Instruct-2507-4bit --host 127.0.0.1 --port 8080 --max-tokens 4096
export MLX_BASE_URL=http://127.0.0.1:8080/v1 MLX_API_KEY=not-needed
inspect eval inspect_evals/gsm8k --model openai-api/mlx/mlx-community/Qwen3-30B-A3B-Instruct-2507-4bit --limit 10

# Harbor   https://github.com/harbor-framework/harbor
harbor run -d "terminal-bench@2.0" -m "<model>" -a "<agent>"

# llama-bench   https://github.com/ggml-org/llama.cpp/blob/master/tools/llama-bench/README.md
llama-bench -m model.gguf -p 512,4096 -n 128 -d 0,8192 -r 5 -o json

# vLLM
vllm bench serve --backend vllm --model <m> --endpoint /v1/completions --dataset-name sharegpt \
  --dataset-path <file> --num-prompts 200 --request-rate 4 --goodput ttft:500 tpot:50

# GuideLLM 0.9 (new syntax)   https://github.com/vllm-project/guidellm
guidellm run --backend kind=openai_http,target=http://localhost:8000 --profile kind=sweep \
  --constraint kind=max_duration,seconds=30 --data kind=synthetic_text,prompt_tokens=256,output_tokens=128
```
Traps, all from the official docs [primary]:
- `mlx_lm.server` defaults to 512 max tokens; long reasoning is cut off unless `--max-tokens` is raised.
- `llama-bench` leaves out tokenization and sampling time, and tests one stream, not a loaded server. `-d` tests speed at context depth.
- Repeated `vllm bench serve` runs can hit the prefix cache and inflate throughput; change `--seed`, restart, or use `vllm bench sweep serve`.
- GuideLLM's older `guidellm benchmark --target ... --rate-type ...` examples do not match the current README.
- `--goodput` takes KEY:VALUE in milliseconds; I confirmed the flag in https://github.com/vllm-project/vllm/blob/main/vllm/benchmarks/serve.py . The combined command above is mine and untested.
- Harbor's `terminus-2` agent has an `api_base` parameter in its source (https://github.com/harbor-framework/harbor/blob/main/src/harbor/agents/terminus_2/terminus_2.py). I did not find an official page with a local-endpoint command.
- Terminal-Bench paper: https://arxiv.org/abs/2601.11868

## 5. Security

### OWASP, current versions
**There is a newer LLM list than the 2025 one.** "OWASP GenAI LLM Top 10 2026": the resource page is dated August 3, 2026; the project's GitHub says August 4. https://genai.owasp.org/resource/owasp-genai-llm-top-10-2026/ ; https://github.com/GenAI-Security-Project/GenAI-LLM-Top10 [primary]. The old page https://genai.owasp.org/llm-top-10/ still shows the 2025 list.

Order for 2026, from the official page links (https://genai.owasp.org/top-10-for-llm-applications-2026/): LLM01 Prompt Injection; LLM02 Sensitive Information Disclosure; LLM03 Excessive Agency (was 06); LLM04 Supply Chain; LLM05 Data and Model Poisoning; LLM06 Unbounded Consumption (was 10); LLM07 Misinformation; LLM08 Hidden Context Exposure (2025 had System Prompt Leakage at 07); LLM09 Vector and Embedding Weaknesses; LLM10 Improper Output Handling (was 05).

**OWASP Top 10 for Agentic Applications 2026**, published December 9, 2025; I found no newer edition. ASI01 Agent Goal Hijack; ASI02 Tool Misuse and Exploitation; ASI03 Identity and Privilege Abuse; ASI04 Agentic Supply Chain Vulnerabilities; ASI05 Unexpected Code Execution (RCE); ASI06 Memory & Context Poisoning; ASI07 Insecure Inter-Agent Communication; ASI08 Cascading Failures; ASI09 Human-Agent Trust Exploitation; ASI10 Rogue Agents. https://genai.owasp.org/resource/owasp-top-10-for-agentic-applications-for-2026/ [primary]. A file with a 2026/11 upload path exists, so the PDF may have been revised; not compared.

NIST: AI 100-2 E2025, adversarial ML taxonomy https://csrc.nist.gov/pubs/ai/100/2/e2025/final ; AI 600-1 generative AI profile https://nvlpubs.nist.gov/nistpubs/ai/NIST.AI.600-1.pdf (links resolve; not read in this session). [primary]

### Model-file supply chain
- **Pickle** can run code on load; prefer safetensors. https://huggingface.co/docs/hub/security-pickle [primary]. Scanners: picklescan 1.0.5 (2026-07-01), fickling 0.1.13 (2026-11-03), modelscan 0.8.8 (2026-02-18), from PyPI. A clean scan is not proof.
- **GGUF chat templates.** Safetensors or GGUF does not mean safe. A template is a Jinja program that runs on every request. A changed template can plant a backdoor with no change to the weights: in the paper, triggered backdoors cut factual accuracy from 90% to 15% on average, across 18 models. https://arxiv.org/abs/2602.04653 [primary]. Demo against a local coding agent: https://quesma.com/blog/gguf-backdoor/ [independent].
  Defence: read the *embedded* template, compare it with the original publisher's, or pass a trusted one with `--chat-template-file` (llama-server uses the model's own by default: https://github.com/ggml-org/llama.cpp/blob/master/tools/server/README.md [primary]). Pin the revision and hash.
- **`trust_remote_code=False` has not been a reliable wall in vLLM.** [primary, NVD]
  - CVE-2026-22807: 0.10.1 to before 0.14.0, `auto_map` code ran without the check https://nvd.nist.gov/vuln/detail/CVE-2026-22807
  - CVE-2026-27893: 0.10.1 to before 0.18.0, hardcoded `True` in two model files https://nvd.nist.gov/vuln/detail/CVE-2026-27893
  - CVE-2026-90553: before 0.28.0, LlavaOnevision2 ignored the flag https://nvd.nist.gov/vuln/detail/CVE-2026-90553
  - CVE-2026-114053: 0.7.3 to before 0.31.0, a request could pick the code revision when remote code is enabled https://nvd.nist.gov/vuln/detail/CVE-2026-114053
  Current vLLM is 0.36.0 (2026-12-25). Lesson: patch, use trusted repos, and still isolate the server.
- llama.cpp's policy says to always run untrusted models in a sandbox, and lists its router and MCP features as not for untrusted environments. https://github.com/ggml-org/llama.cpp/blob/master/SECURITY.md [primary]
- llama-server binds 127.0.0.1 by default and has `--api-key`; its `--tools` option is experimental and runs in the host environment by default. (server README above) [primary]
- vLLM: traffic between nodes is "insecure by default"; use an isolated network and `--allowed-media-domains`. https://docs.vllm.ai/en/latest/usage/security/ [primary]

### Prompt injection
- **Lethal trifecta** (Simon Willison, 2025-06-16): private data + untrusted content + external communication. https://simonwillison.net/2025/Jun/16/the-lethal-trifecta/ [primary for the term]
- **Agents Rule of Two** (Meta, 2025-10-31): until injection can be reliably detected, an agent session should have no more than two of [A] untrustworthy inputs, [B] sensitive systems or private data, [C] state change or external communication. https://ai.meta.com/blog/practical-ai-agent-security/ [primary]
- Papers: indirect prompt injection https://arxiv.org/abs/2302.12173 ; CaMeL, "Defeating Prompt Injections by Design" https://arxiv.org/abs/2503.18813
- Running the model locally does not remove this risk. It removes one third party, not the untrusted input.

### Sandboxing on macOS, late 2026
| Option | State | Use for |
|---|---|---|
| Apple `container` 1.8.0 (2026-12-15) | One light VM per container; Apple silicon; macOS 26 or later; Apache-2.0. Freed memory is not returned to macOS until restart | Free default for running agent tools https://github.com/apple/container ; https://github.com/apple/container/blob/main/docs/technical-overview.md [primary] |
| Docker Sandboxes (`sbx`) | microVM per sandbox, network policy through a host proxy, credential injection, clone mode with read-only host repo. A mounted workspace is still writable; local stdio MCP servers run on the host. Needs `sbx login` | Coding agents https://docs.docker.com/sandboxes/ ; https://docs.docker.com/sandboxes/security/ [primary] |
| Seatbelt / `sandbox-exec` | Man page says DEPRECATED, but it works: on this Mac (macOS 27.3) a `(deny network*)` profile blocked curl (checked 2026-12-28). Unsloth's "High" sandbox and Claude Code's Bash sandbox build on OS-level sandboxing | Quick no-network runs; not a sole boundary https://unsloth.ai/docs/new/studio/sandboxing-in-unsloth [primary] |
| Claude Code Bash sandboxing | Off until turned on; its docs say it "isn't a security boundary" and point to a container or VM | Catching mistakes https://code.claude.com/docs/en/sandboxing [primary] |

```bash
sandbox-exec -p '(version 1)(allow default)(deny network*)' <command>   # tested here
container system start && container run --rm alpine echo hello            # from the README, not run
```
Metal GPU access from inside these Linux VMs was not checked. A simple design avoids the question: keep the model server on the host, bound to localhost, and put only the *tools* in the sandbox.

## 6. Learning sources (page opened on 2026-12-28 unless noted)
| Source | Why |
|---|---|
| Stanford CS336 https://cs336.stanford.edu | Build a language model from scratch; Spring 2026 edition with YouTube playlist |
| "How To Scale Your Model" https://jax-ml.github.io/scaling-book/ | Best free maths for prefill, decode and KV limits |
| "Inference Engineering", Philip Kiely, Baseten Books https://www.baseten.co/inference-engineering/ | Whole book on serving; vendor-published |
| Sebastian Raschka https://magazine.sebastianraschka.com ; KV cache from scratch https://magazine.sebastianraschka.com/p/coding-the-kv-cache-in-llms ; architecture gallery https://sebastianraschka.com/llm-architecture-gallery/ ; code https://github.com/rasbt/LLMs-from-scratch | Clear code and model-architecture comparisons |
| Karpathy, Zero to Hero https://karpathy.ai/zero-to-hero.html ; nanochat https://github.com/karpathy/nanochat | Build it yourself, end to end |
| Maarten Grootendorst https://newsletter.maartengrootendorst.com ; https://github.com/HandsOnLLM/Hands-On-Large-Language-Models | Best visual guides (quantization, MoE) |
| Chip Huyen, AI Engineering https://huyenchip.com/books/ ; https://github.com/chiphuyen/aie-book | Standard book for the AI engineer role |
| Hugging Face courses https://huggingface.co/learn (LLM, agents, MCP, smol-course) | Free, hands-on |
| Hamel Husain https://hamel.dev | Practical evals |
| Simon Willison https://simonwillison.net | Daily local-model and prompt-injection notes |
| vLLM blog https://vllm.ai/blog ; LMSYS/SGLang https://www.lmsys.org/blog/ | Engine changes from the authors |
| GPU MODE https://www.gpumode.com ; https://github.com/gpu-mode/lectures | GPU and kernel lectures, active community |
| llama.cpp discussions https://github.com/ggml-org/llama.cpp/discussions ; MLX discussions https://github.com/ml-explore/mlx/discussions | Where local-inference facts appear first |
| r/LocalLLaMA https://www.reddit.com/r/LocalLLaMA/ | Largest local-LLM forum; good for leads, weak as proof. Reddit blocked my fetch; third-party counts disagree (about 730K-760K members) [weak] |
| Strix Halo Wiki https://strixhalo.wiki | Community notes for the AMD machine [independent]; page opened, content not reviewed |

## 7. News that touches the course
- NVIDIA agreed on 2026-09-03 to buy Hugging Face for about $13 billion; closing is expected in the first half of 2027, pending regulators, and Hugging Face is to stay an open platform. https://semafor.com/article/09/03/2026/nvidia-to-buy-hugging-face-for-nearly-13-billion ; https://www.euronews.com/2026/09/03/nvidia-to-buy-open-source-ai-hub-hugging-face-for-129bn [weak: read as search snippets, though several news outlets agree]

## 8. Not verified / open
- No command in this file was run except the `sandbox-exec` test and the arithmetic. No fine-tune, benchmark or GGUF export was tried on the M5 Max or the Ryzen machine.
- On-prem jobs at banks, government and hospitals (Workday etc.) are missing from the tally.
- Salaries: only some posts list them (example: CoreWeave $153,000-$204,000; GitLab evaluations $115,200-$194,400, US). Not tallied.
- Unsloth Strix Halo training speed, and whether every feature works there: vendor claim only.
- MLX adapter to PEFT conversion: no official tool found, but I did not search deeply.
- Current SGLang security record, LiteLLM and other gateway supply-chain incidents: not researched.
- Learning sources were checked for existence, not reviewed in full.
