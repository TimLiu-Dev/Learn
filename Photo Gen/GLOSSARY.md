# Glossary

Every lesson uses these words in this way.

## Photos and likeness
- **Rung:** a step on the ladder in Lesson 01: shoot, edit, references, LoRA. Use the lowest one that works.
- **Likeness:** how much a picture looks like the real you.
- **Drift:** the face slowly becoming someone else through edits or generation.
- **Pass mark:** the lowest likeness score that still counts as you, worked out from your own real photos.
- **Content Credentials (C2PA):** signed information in a file about how it was made. **SynthID** is Google's invisible watermark.

## How image models work
- **Latent:** the small, compressed picture the model works on, 8 times smaller on each side.
- **VAE:** the part that turns pixels into a latent and back.
- **Denoiser:** the part that cleans up noise step by step.
- **Seed:** the number that fixes the starting noise.
- **Steps:** how many times the denoiser runs.
- **Guidance (CFG):** how strongly the prompt pulls the picture.
- **Sampler / scheduler:** how each step is taken / how much noise is left after it.
- **Rectified flow:** training that gives nearly straight paths from noise to picture.
- **Distilled model:** a copy trained to finish in a few big steps. **Base** is the version before that, used for training.
- **bf16, int8, GGUF:** ways to store a model's numbers. Smaller ones save memory and lose some detail.

## Editing and training
- **Mask:** a black-and-white picture saying where changes are allowed. White may change, black is kept.
- **Denoise:** how much of the masked area is redrawn, from 0 (nothing) to 1 (everything).
- **Inpainting / outpainting:** redrawing part of a photo / extending it past its edges.
- **Reference photo:** a picture given to the model with the prompt to show who or what to draw.
- **LoRA:** a small add-on file that teaches a model one subject.
- **Trigger word:** the made-up word that calls up your LoRA (`ohwxman` in this course).
- **Checkpoint:** a copy of the LoRA saved during training.
- **Overtrained:** a LoRA that copies its training photos and no longer follows the prompt.

## Video
- **First frame:** the picture a clip starts from. Mistakes in it stay in the whole clip.
- **Image-to-video:** making a clip from a photo and a motion prompt.
- **Driving video:** the clip whose movement is copied.
- **Motion transfer:** making the person in a photo copy the driving video.
- **Avatar model:** makes a photo speak from a voice recording.
- **Frame interpolation:** adding frames in between for smoother movement.
- **Face swap:** replacing only the inner face in a picture or video. **Character replacement** changes the whole person.

## Professional work
- **Control image:** a pose, depth or edge picture that fixes where things go.
- **Subgraph:** several ComfyUI nodes folded into one.
- **Custom node:** a small program added to ComfyUI. It can do anything a program can do.
- **Blind test:** people choose without knowing which setting made which picture.
- **Cost per accepted picture:** all costs divided by the pictures that passed.
- **Idempotency key:** a name for one order, so a repeated request doesn't make a second job.
- **Webhook:** a message your server sends when a job is finished.
- **Cold start:** the wait while a sleeping GPU worker starts and loads the model.

## Private studio
- **Unfiltered:** no company checks the prompt or result. The licence and the law still apply.
- **`.safetensors`:** a model file that holds only numbers and a description. Older types can hide code.
