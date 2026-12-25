import time


class TemporaryError(Exception):
    def __init__(self, message="", retry_after=None):
        super().__init__(message)
        self.retry_after = retry_after


def retry(call, attempts=5, base=1.0, max_delay=30.0, sleep=time.sleep):
    for attempt in range(attempts):
        try:
            return call()
        except Exception:
            sleep(base * attempt)
    return None
