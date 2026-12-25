"""Your loop with a real model. This costs a little money.

  ant auth login   # or set ANTHROPIC_API_KEY, ant CLI: https://platform.claude.com/docs/en/cli-sdks-libraries/cli/quickstart
  uv run python -m p3_tool_loop.live "Which order is late, and by how many days?"
"""

import sys
from datetime import date

import anthropic

from p3_tool_loop.agent import run_agent

ORDERS = {"A-1": "2027-01-10", "A-2": "2027-02-20"}

SCHEMAS = [
    {
        "name": "list_orders",
        "description": "List all open orders with the date on which each one was promised.",
        "input_schema": {"type": "object", "properties": {}, "additionalProperties": False},
        "strict": True,
    },
    {
        "name": "days_between",
        "description": "Count the days from one date to another. Use it instead of calculating yourself.",
        "input_schema": {
            "type": "object",
            "properties": {
                "start": {"type": "string", "description": "YYYY-MM-DD"},
                "end": {"type": "string", "description": "YYYY-MM-DD"},
            },
            "required": ["start", "end"],
            "additionalProperties": False,
        },
        "strict": True,
    },
]
TOOLS = {
    "list_orders": lambda: f"Today is 2027-02-01. Promised dates: {ORDERS}",
    "days_between": lambda start, end: str((date.fromisoformat(end) - date.fromisoformat(start)).days),
}

if __name__ == "__main__":
    print(run_agent(anthropic.Anthropic(), " ".join(sys.argv[1:]) or "Which order is late?", SCHEMAS, TOOLS))
