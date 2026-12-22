# Mobile On-Device AI (2027) Resources

Curated high-trust primary sources backing this workspace. Keep entries annotated and prune anything stale or promotional.

## Knowledge

- [Android Developers: Gemini Nano & AI Edge SDK](https://developer.android.com/ai/gemini-nano)
  Official Android platform docs for `AICore`, Gemini Nano eligibility, and system-level on-device GenAI. Use for: Lessons 01, 04, and Capstone 1.
- [Google AI Edge: LiteRT-LM Documentation](https://ai.google.dev/edge/litert-lm)
  Official docs for running open-weight LLMs (e.g., Gemma) on Android with Kotlin APIs, `.litertlm` bundles, streaming, and tool use. Use for: Lessons 01, 06, 14, and both Capstones.
- [PyTorch ExecuTorch: Qualcomm AI Engine Backend](https://docs.pytorch.org/executorch/stable/backends-qualcomm.html)
  Official guide for lowering PyTorch models with `torch.export` and `torchao` to Qualcomm Hexagon NPU (HTP) on Snapdragon 8 Gen 1–8 Elite (SM8750). Use for: Lessons 09, 10, and Capstone 2.
- [PyTorch ExecuTorch: Building an Android Demo App](https://docs.pytorch.org/executorch/stable/getting-started-android-demo-app.html)
  Step-by-step AAR/runtime integration for running `.pte` models on Android. Use for: Lesson 09.
- [Qualcomm Documentation Portal (QNN / QAIRT)](https://docs.qualcomm.com)
  Primary reference for Qualcomm AI Engine Direct (QNN), HTP backend stubs/skels, context binaries, and architecture versions (SM8750). Use for: Lessons 10, 11, and Capstone 2.
- [Qualcomm AI Hub](https://aihub.qualcomm.com)
  Pre-optimized models and device-cloud validation examples targeting Snapdragon NPU, GPU, and CPU. Use for: Lessons 05, 08, 10.
- [Perfetto: System Tracing & Android Profiling](https://perfetto.dev/)
  Official docs for capturing CPU, scheduling, memory, and custom trace sections on Android ([Perfetto UI](https://ui.perfetto.dev/)). Use for: Lesson 11 and both Capstones.
- [ggml-org/llama.cpp (GitHub)](https://github.com/ggml-org/llama.cpp)
  Reference C/C++ local LLM inference engine (GGUF, ARM64 NEON/i8mm, Vulkan). Use for: Lesson 11 and Z13/M5 Max comparisons.
- [ml-explore/mlx](https://github.com/ml-explore/mlx) & [ml-explore/mlx-lm](https://github.com/ml-explore/mlx-lm)
  Apple Silicon array & LLM fine-tuning (LoRA/QLoRA) frameworks ideal for the M5 Max 128GB workstation. Use for: Lesson 15 and Capstone 2.

## Wisdom (Communities)

- [r/LocalLLaMA](https://www.reddit.com/r/LocalLLaMA/)
  High-signal practitioner community for quantization benchmarks, GGUF/INT4 regressions, mobile/laptop inference speeds, and open-weight model releases. Use for: sanity-checking real-world tok/s and quantization tradeoffs.
- [r/androiddev](https://www.reddit.com/r/androiddev/)
  Experienced Android engineering community. Use for: feedback on Compose streaming jank, Foreground Services, Play Store delivery, and APK sizing.
- [ExecuTorch GitHub Discussions / Issues](https://github.com/pytorch/executorch)
  Direct channel with Meta and Qualcomm runtime engineers on QNN HTP op coverage and lowering failures. Use for: Lesson 09–10 debugging.
- [llama.cpp GitHub Discussions](https://github.com/ggml-org/llama.cpp/discussions)
  Primary forum for GGML quantization formats, ARM64 intrinsics, and mobile RAM tuning. Use for: Lesson 11.

## Gaps

- Canonical direct URL for Samsung Galaxy S25 Ultra / One UI-specific `AICore` version rollout notes & thermal throttling skin-temp thresholds (verify empirically on the user's own S25 Ultra via `adb shell dumpsys`).
- Stable late-2026 Maven coordinate matrix for `com.google.mlkit:genai-*` and `com.google.ai.edge.litertlm:litertlm-android` across beta/GA releases (always verify exact version before pinning in Gradle).
- Direct primary source for `ModelSync` differential OTA API details (verify against latest Google AI Edge release notes during Lesson 16).
