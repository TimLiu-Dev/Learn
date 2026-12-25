def key(version):
    return version.split(".")


def newest(versions):
    return max(versions, key=key)


def is_update(installed, offered):
    return key(offered) >= key(installed)
