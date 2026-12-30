"""Speak a text and write down a recording, both on this machine.

    python3.11 speech.py speak "The meeting starts at ten." meeting.wav
    python3.11 speech.py listen meeting.wav
    python3.11 speech.py test            speaks four sentences, listens to them, and counts the wrong words

It downloads two small models: Phonon 31M (speaks) and Cohere Transcribe 2 Nano (listens).
"""
import re
import sys
import time
import wave
from pathlib import Path

SENTENCES = [
    "Please move the meeting with Doctor Hansen to Thursday at half past nine.",
    "The invoice is two thousand six hundred eighteen euros and fifty one cents.",
    "Qwen and Mistral run on oMLX, but the iPad connects through Tailscale.",
    "Restart the server, wait ten seconds, and then check the health page again.",
]


def speak(text, path):
    import ptts
    ptts.TTS("hf://gradium/phonon-31m-en", lang="en", quant="q8").save(path, text, voice="Easton")


_listener = None


def listen(path):
    global _listener
    if _listener is None:
        from mlx_audio.stt import load
        _listener = load("CohereLabs/cohere-transcribe-2.0-nano")
    return _listener.generate(str(path), language="en").text.strip()


def words(text):
    return re.findall(r"[\w']+", text.lower())


def word_error_rate(right, heard):
    """Smallest number of wrong, missing and extra words, divided by the number of right words."""
    right, heard = words(right), words(heard)
    row = list(range(len(heard) + 1))
    for i, expected in enumerate(right, 1):
        previous, row = row, [i]
        for j, word in enumerate(heard, 1):
            row.append(min(previous[j] + 1, row[j - 1] + 1, previous[j - 1] + (expected != word)))
    return row[-1] / len(right)


def seconds(path):
    with wave.open(str(path)) as file:
        return file.getnframes() / file.getframerate()


if __name__ == "__main__":
    if sys.argv[1:2] == ["speak"] and len(sys.argv) == 4:
        speak(sys.argv[2], sys.argv[3])
    elif sys.argv[1:2] == ["listen"] and len(sys.argv) == 3:
        print(listen(sys.argv[2]))
    elif sys.argv[1:] == ["test"]:
        for number, sentence in enumerate(SENTENCES, 1):
            path = Path(__file__).resolve().parent / "files" / f"sentence-{number}.wav"
            start = time.perf_counter()
            speak(sentence, str(path))
            middle = time.perf_counter()
            heard = listen(path)
            print(f"{word_error_rate(sentence, heard):4.0%} wrong  {seconds(path):.1f} s of sound, spoken in {middle - start:.1f} s, "
                  f"written in {time.perf_counter() - middle:.1f} s\n     {heard}")
    else:
        raise SystemExit(__doc__)
