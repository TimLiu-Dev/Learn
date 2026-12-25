import time


class TemporaryError(Exception):
    def __init__(self, message="", retry_after=None):
        super().__init__(message)
        self.retry_after = retry_after


def retry(call, attempts=5, base=1.0, max_delay=30.0, sleep=time.sleep):
    for attempt in range(attempts):
        try:
            return call()
        except TemporaryError as error:
            if attempt == attempts - 1:
                raise
            delay = min(base * 2**attempt, max_delay)
            sleep(delay if error.retry_after is None else error.retry_after)
