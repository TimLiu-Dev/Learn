# Mobile On-Device AI (2027) Resources

Links and versions checked on December 24, 2026.

## Knowledge

- [Google Machine Learning Crash Course](https://developers.google.com/machine-learning/crash-course)
  Free course with exercises. Use for: L01.
- [The Illustrated Transformer](https://jalammar.github.io/illustrated-transformer/)
  Pictures of attention. Use for: L03.
- [Android Developers: AI on Android](https://developer.android.com/ai/overview)
  The official map of all options. Use for: L02.
- [ComponentCallbacks2 reference](https://developer.android.com/reference/android/content/ComponentCallbacks2) and [Android 17 changes for all apps](https://developer.android.com/about/versions/17/behavior-changes-all)
  Which memory signals still arrive, and the app memory limit. Use for: L04.
- [ML Kit GenAI](https://developers.google.com/ml-kit/genai) and [Speech Recognition](https://developers.google.com/ml-kit/genai/speech-recognition/android)
  Supported phones, limits, API. Use for: L05, L09.
- [LiteRT for Android](https://developers.google.com/edge/litert/android) and [LiteRT NPU guide](https://developers.google.com/edge/litert/next/npu), [Qualcomm chips](https://developers.google.com/edge/litert/next/qualcomm)
  CompiledModel API, NPU setup and supported chips. Use for: L06, L12.
- [LiteRT-LM Kotlin guide](https://developers.google.com/edge/litert-lm/android) and [Gemma 4 E2B model page](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm)
  API, files, measured speed. Use for: L07, L16, both capstones.
- [EmbeddingGemma 2, text, 270M](https://huggingface.co/litert-community/embeddinggemma-2-text-270m-litert-lm) and [its model card](https://huggingface.co/google/embeddinggemma-2)
  Files for all phones and for SM8750, Apache 2.0, the text forms for documents and questions. Use for: L12, L13, Capstone 1.
- [LiteRT samples](https://github.com/google-ai-edge/litert-samples)
  Google's complete Kotlin apps, also for the NPU. Use for: L06, L12.
- [Your AI Product Needs Evals](https://hamel.dev/blog/posts/evals/) and [NIST: confidence intervals](https://www.itl.nist.gov/div898/handbook/prc/section2/prc241.htm)
  How to test AI features. Use for: L08.
- [ExecuTorch on Android](https://docs.pytorch.org/executorch/stable/using-executorch-android.html), [quantization](https://docs.pytorch.org/executorch/stable/quantization-overview.html), [Qualcomm backend](https://docs.pytorch.org/executorch/stable/backends-qualcomm.html)
  Use for: L10, L17.
- [Android Thermal API](https://developer.android.com/games/optimize/adpf/thermal), [Perfetto](https://perfetto.dev/docs/), [16 KB pages](https://developer.android.com/guide/practices/page-sizes)
  Use for: L11.
- [SQLite FTS5](https://www.sqlite.org/fts5.html) and [the RRF paper](https://cormack.uwaterloo.ca/cormacksigir09-rrf.pdf)
  Use for: L13, Capstone 1.
- [Play for On-device AI](https://developer.android.com/google/play/on-device-ai) and [Firebase AI Logic hybrid](https://firebase.google.com/docs/ai-logic/hybrid/android/get-started)
  Use for: L14.
- [OWASP Top 10 for LLM Applications](https://genai.owasp.org/llm-top-10/) ([2026 edition](https://genai.owasp.org/resource/owasp-genai-llm-top-10-2026/)) and [AppFunctions](https://developer.android.com/ai/appfunctions)
  Use for: L16, Capstone 2.
- [mlx-lm LoRA guide](https://github.com/ml-explore/mlx-lm/blob/main/mlx_lm/LORA.md) and [Gemma export guide](https://gemma.ai/tuning/export/)
  Use for: L18.
- Papers: [Attention](https://arxiv.org/abs/1706.03762), [GQA](https://arxiv.org/abs/2305.13245), [integer quantization](https://arxiv.org/abs/1712.05877), [speculative decoding](https://arxiv.org/abs/2211.17192), [LoRA](https://arxiv.org/abs/2106.09685), [QLoRA](https://arxiv.org/abs/2305.14314).

## Wisdom (Communities)

- Google Developer Groups in your city, and the Kotlin Slack.
  Use for: mock interviews, feedback on your app.
- [LiteRT-LM issues](https://github.com/google-ai-edge/LiteRT-LM/issues) and [ExecuTorch issues](https://github.com/pytorch/executorch/issues)
  The engineers answer here. Use for: errors in L07, L12, L17. A good bug report also helps you to be seen.
- [r/androiddev](https://www.reddit.com/r/androiddev/) and [r/LocalLLaMA](https://www.reddit.com/r/LocalLLaMA/)
  Good for experience reports. Not a source for facts: check numbers yourself.

## Gaps

- No official speed numbers for Gemma 4 on the Galaxy S25 Ultra. Measure them in L07.
- No official NPU file of Gemma 4 E2B for SM8750 (December 2026). Check the model page again before Capstone 1.
- `ModelSync` exists in LiteRT-LM 0.21.0 (partial model updates), but we found no documentation. Do not depend on it yet.
- The exact Android 17 memory limit for a 12 GB phone is not published. Read it on the phone.
