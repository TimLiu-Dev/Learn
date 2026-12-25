from versions import is_update, newest


def test_numbers():
    assert newest(["1.9.0", "1.10.0", "1.2.0"]) == "1.10.0"


def test_same_version_is_no_update():
    assert not is_update("1.2.0", "1.2.0")
