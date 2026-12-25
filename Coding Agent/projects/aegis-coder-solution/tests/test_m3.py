from conftest import reply, tool
from microcoder.agent import run_agent

from compact import Compactor, as_text


def test_as_text():
    messages = [
        {"role": "user", "content": "Repair it."},
        {"role": "assistant", "content": reply("I look.", tool("read_file", path="a.py")).content},
        {"role": "user", "content": [{"type": "tool_result", "tool_use_id": "t1", "content": "x" * 50}]},
        {"role": "assistant", "content": [{"type": "thinking", "thinking": "secret thoughts", "signature": "s"}, {"type": "text", "text": ""}]},
    ]
    assert as_text(messages, result_limit=10).split("\n\n") == ["USER: Repair it.", "ASSISTANT: I look.", 'CALL: read_file {"path": "a.py"}', "RESULT: " + "x" * 10 + " ... (cut)"]


def test_a_run_goes_on_after_compaction(ws):
    requests, replies = [], [
        reply(tool("run_tests"), tokens=100),
        reply(tool("read_file", id="t2", path="calc.py"), tokens=900),  # over the limit
        reply(tool("edit_file", id="t3", path="calc.py", old="a - b", new="a + b"), tokens=200),
        reply("Repaired.", tokens=300),
    ]

    def ask(messages):
        requests.append(list(messages))
        return replies[len(requests) - 1]

    compactor = Compactor(ask, lambda text: f"SUMMARY of {text.count('CALL')} calls", limit=500)
    result = run_agent(ws, "Repair add(). Do not change its name.", compactor)
    assert result.status == "done" and compactor.count == 1
    assert [len(r) for r in requests] == [1, 3, 1, 3]
    new = requests[2][0]
    assert new["role"] == "user" and "Do not change its name." in new["content"] and "SUMMARY of 2 calls" in new["content"]
    assert "return a - b" in new["content"]  # the last result was not seen before
    assert requests[3][0] is new  # only one compaction, and then the start stays the same


def test_the_last_message_is_complete_and_also_in_the_summary():
    record, sent = [], []
    messages = [{"role": "user", "content": "Repair it."}, {"role": "assistant", "content": reply(tool("run_tests")).content},
                {"role": "user", "content": [{"type": "tool_result", "tool_use_id": "t1", "content": "START" + "x" * 5000 + "END"}]}]
    compactor = Compactor(lambda m: sent.append(m) or reply("ok", tokens=900), lambda text: record.append(text) or "S", limit=500)
    compactor(messages[:1])
    compactor(messages)
    assert "xEND" in sent[1][0]["content"] and "START" in record[0]


def test_no_open_tool_results(ws):
    """Each tool_result in a request must have its tool_use in the same request."""
    seen = []

    def ask(messages):
        calls = {b.id for m in messages if m["role"] == "assistant" for b in m["content"] if b.type == "tool_use"}
        results = {b["tool_use_id"] for m in messages if m["role"] == "user" and isinstance(m["content"], list) for b in m["content"]}
        assert results <= calls
        seen.append(1)
        return reply(tool("search", id=f"t{len(seen)}", pattern=str(len(seen))), tokens=100 * (len(seen) % 3)) if len(seen) < 9 else reply("Done.")

    compactor = Compactor(ask, lambda text: "S", limit=150)
    run_agent(ws, "x", compactor)
    assert compactor.count >= 2


def test_below_the_limit_nothing_changes(ws):
    messages = [{"role": "user", "content": "x"}]
    got = []
    compactor = Compactor(lambda m: got.append(m) or reply("ok"), lambda text: 1 / 0, limit=100)
    compactor(messages)
    compactor(messages)
    assert got == [messages, messages]
