"""mlx_lm_lora.train loads this file with --reward-functions-file. It connects your rewards to the trainer."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from mlx_lm_lora.trainer.grpo_reward_functions import register_reward_function  # noqa: E402

import my_rewards  # noqa: E402


@register_reward_function()
def looks_right(prompts, completions, answer, types=None):
    return [my_rewards.format_reward(c, a) for c, a in zip(completions, answer)]


@register_reward_function()
def is_right(prompts, completions, answer, types=None):
    return [my_rewards.correct_reward(c, a) for c, a in zip(completions, answer)]
