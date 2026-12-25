def key(version):
    number, _, suffix = version.removeprefix("v").partition("-")
    parts = [int(p) for p in number.split(".")]
    while parts and parts[-1] == 0:
        parts.pop()
    if not suffix:
        return parts, 1, []
    return parts, 0, [(0, int(p), "") if p.isdigit() else (1, 0, p) for p in suffix.split(".")]


def newest(versions):
    return max(versions, key=key)


def is_update(installed, offered):
    return key(offered) > key(installed)
