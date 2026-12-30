"""Settings: base.ini first, then the file of the build. Later values win."""
import configparser

# Slow networks need more time: uploads get this factor.
UPLOAD_FACTOR = 2


def load(build):
    parser = configparser.ConfigParser()
    parser.read(["config/base.ini", f"config/{build}.ini"])
    return parser["network"]


def upload_seconds(build):
    return load(build).getint("upload_timeout") * UPLOAD_FACTOR
