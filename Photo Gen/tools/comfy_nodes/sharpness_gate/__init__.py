"""Sharpness Gate: a small ComfyUI node (V3 schema) that drops blurry images from a batch.

Copy this folder into ComfyUI/custom_nodes/ and restart ComfyUI.
"""
import torch
from comfy_api.latest import ComfyExtension, io


def sharpness(images):
    """Variance of the Laplacian per image. Input: [batch, height, width, rgb], values 0 to 1."""
    grey = images[..., :3].mean(dim=-1)
    lap = (
        -4 * grey[:, 1:-1, 1:-1]
        + grey[:, :-2, 1:-1] + grey[:, 2:, 1:-1]
        + grey[:, 1:-1, :-2] + grey[:, 1:-1, 2:]
    )
    return lap.flatten(1).var(dim=1)


class SharpnessGate(io.ComfyNode):
    @classmethod
    def define_schema(cls) -> io.Schema:
        return io.Schema(
            node_id="SharpnessGate",
            display_name="Sharpness Gate",
            category="image/filter",
            inputs=[
                io.Image.Input("images"),
                io.Int.Input("keep", default=2, min=1, max=64, tooltip="How many of the sharpest images to keep"),
            ],
            outputs=[io.Image.Output(display_name="sharpest"), io.String.Output(display_name="scores")],
        )

    @classmethod
    def execute(cls, images, keep) -> io.NodeOutput:
        scores = sharpness(images)
        best = torch.topk(scores, min(keep, len(scores))).indices
        return io.NodeOutput(images[best], ", ".join(f"{s:.5f}" for s in scores.tolist()))


class SharpnessGateExtension(ComfyExtension):
    async def get_node_list(self) -> list[type[io.ComfyNode]]:
        return [SharpnessGate]


async def comfy_entrypoint() -> ComfyExtension:
    return SharpnessGateExtension()
