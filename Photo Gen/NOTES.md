# Working notes

## Learner
- Junior Android developer. Has not started the lessons (as of 2026-12-25).
- Prefers short HTML lessons, "do it now" labs, and quizzes that explain each option.
- Phone: another course's notes mention a Galaxy S25 Ultra. Confirm before giving phone-specific advice.

## Machines
- **MacBook Pro M5 Max, 128 GB** (checked 2026-12-25): macOS 27.3, system Python 3.9.6 (too old), Homebrew Python 3.11, no `uv`. Comfy Desktop installed, ComfyUI 0.46.4 (newest was 0.50.0), shared models in `~/ComfyUI-Shared`. Existing models are mostly SDXL/Pony, InstantID and Wan 2.1.
- **ROG Flow Z13, 128 GB** (from the learner, not checked): Windows can give up to 96 GB to graphics.
- Google AI Pro covers the Gemini app. API use is billed separately.

## Course design
- Four tracks: Photos 01-14, Video 15-19, Senior professional 20-25, Private studio 26 (optional). Profile photos come first.
- Fast route: 01, 02, 03, 14. Part C (09-11) only if likeness drifts, or for the professional track.
- The learner asked to remove nothing. The first version is in `archive/` with a warning banner.
- Private studio: setup, licences, safety and law only. No sexual prompts, workflows or images.
- `rank_likeness.py` uses InsightFace models: personal use only, never in paid work.
- Quiz rule: four options, equal word counts, varied correct position.

## Tested on 2026-12-25 (on the Mac)
- `prep_photos.py`, `export_photos.py`, `face_mask.py`, `rank_likeness.py`: ran on sample images.
- `comfy_sweep.py`: ran against a small fake ComfyUI server, including previews and an error.
- `hosted_edit.py`: request format checked against a fake server.
- `mflux` command options exist in the current release, and the Lesson 11 training settings pass `mflux-train --dry-run`. No model was downloaded or run.
- `sharpness_gate` node and `comfy_sweep.py`: ran in the installed ComfyUI 0.46 on the CPU, with a separate data folder.
- `job_server.py`: ran against real ComfyUI. Checked retries, a reused key, bad input, the daily limit, a failing job, a refused webhook and restart recovery.
- `blind_ab.py`: clicked through in Chrome and scored. `join_clips.sh`: joined clips of different sizes, one without sound.
- All pages opened in Chrome at desktop and phone width; quizzes and sliders respond.

## Not tested: check together when the learner gets there
- Paid calls to Google, OpenAI and Black Forest Labs.
- Real `mflux` generation, ComfyUI workflows, LoRA training (Mac and rented GPU), RunPod steps, all Z13 steps.
- Everything that needs a video model: `ltx-2-mlx`, Wan, Wan Animate 2, SCAIL-2, LongCat, MiniMax H3. Commands and settings come from their documentation and ComfyUI's templates.
- FaceFusion, Comfy API deployment, RunPod Serverless, `gitleaks`, the encrypted disk image steps.
- The full text of the FLUX Kommunity licence (behind the model page sign-in).
- Quality of any model on the learner's face. I found no independent test of likeness for the current hosted models.

## Recheck in 2027
- LongCat avatar: has built-in ComfyUI support arrived? LTX-2.5 on the Mac: newer `ltx-2-mlx` release?
- `gpt-image-2` ends 2027-02-10; `gemini-2.5-flash-image` ends 2027-03-15.
- Recheck model lists at Lessons 03, 07, 15 and 16, licences at 23, prices at 03 and 10, Tinder and LinkedIn rules at 01.
