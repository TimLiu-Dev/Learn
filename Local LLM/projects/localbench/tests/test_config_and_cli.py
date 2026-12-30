"""These tests pass from the start: the config file and the command line are finished."""
import pytest

from localbench.__main__ import main
from localbench.config import ConfigError, load

GOOD = '[run]\nrepeats = 1\n[[target]]\nname = "a"\nbase = "http://127.0.0.1:9/v1"\nmodel = "m"\nmachine = "x"\nruntime = "y"\nsettings = "z"\n'


def test_good_file(tmp_path):
    (tmp_path / "c.toml").write_text(GOOD)
    config = load(tmp_path / "c.toml")
    assert (config.plan.repeats, config.plan.parallel, config.targets[0].name) == (1, (1, 2, 4), "a")


@pytest.mark.parametrize("text, hint", [("[run]\nrepeats = 1\n", "target"), (GOOD.replace('model = "m"\n', ""), "model"),
                                        (GOOD.replace("repeats", "repeat"), "repeat"), (GOOD.replace("= 1", "= 0"), "1 or more")])
def test_mistakes_have_a_message(tmp_path, text, hint):
    (tmp_path / "c.toml").write_text(text)
    with pytest.raises(ConfigError, match=hint):
        load(tmp_path / "c.toml")


def test_example_file_is_valid():
    assert load("localbench.example.toml").targets[0].name == "mac-qwen4"


def test_cli(tmp_path, capsys):
    (tmp_path / "c.toml").write_text(GOOD)
    assert main(["check", str(tmp_path / "c.toml")]) == 1
    assert "no answer" in capsys.readouterr().out
